#!/usr/bin/env bash
#
# Validate links in .claude folder
# Checks that all references to agents, skills, commands, and files are valid
#
# Usage: ./validate-links.sh [OPTIONS] [PROJECT_PATH]
#
# Options:
#   --quiet, -q    Only show errors and summary (no OK messages)
#   --help, -h     Show this help message
#
# Arguments:
#   PROJECT_PATH   Path to JUDO project root (default: auto-detect from script location or current directory)
#
# Examples:
#   ./validate-links.sh                           # Auto-detect project
#   ./validate-links.sh /path/to/project          # Explicit project path
#   ./validate-links.sh --quiet /path/to/project  # Quiet mode
#   bash validate-links.sh ~/my-judo-project      # Run from anywhere
#

set -e

QUIET=false
PROJECT_PATH=""

# Parse arguments
while [[ $# -gt 0 ]]; do
    case $1 in
        --quiet|-q)
            QUIET=true
            shift
            ;;
        --help|-h)
            head -25 "$0" | tail -23
            exit 0
            ;;
        -*)
            echo "Unknown option: $1"
            exit 1
            ;;
        *)
            PROJECT_PATH="$1"
            shift
            ;;
    esac
done

# Determine project root
if [[ -n "$PROJECT_PATH" ]]; then
    # Explicit path provided
    PROJECT_ROOT="$(cd "$PROJECT_PATH" 2>/dev/null && pwd)" || {
        echo "ERROR: Cannot access project path: $PROJECT_PATH"
        exit 1
    }
elif [[ -f ".claude/settings.local.json" ]] || [[ -d ".claude/agents" ]]; then
    # Current directory is a JUDO project
    PROJECT_ROOT="$(pwd)"
else
    # Try to find project root from script location
    SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

    # Check if script is in .claude/skills/doctester/
    if [[ "$SCRIPT_DIR" == *"/.claude/skills/doctester" ]]; then
        PROJECT_ROOT="$(cd "$SCRIPT_DIR/../../.." && pwd)"
    # Check if script is in .claude/
    elif [[ "$SCRIPT_DIR" == *"/.claude" ]]; then
        PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
    else
        echo "ERROR: Cannot determine project root."
        echo "Please provide project path: $0 /path/to/project"
        exit 1
    fi
fi

CLAUDE_DIR="$PROJECT_ROOT/.claude"

# Verify .claude directory exists
if [[ ! -d "$CLAUDE_DIR" ]]; then
    echo "ERROR: .claude directory not found at $CLAUDE_DIR"
    echo "Is this a JUDO project with Claude Code support enabled?"
    exit 1
fi

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Use temp files to track counts across subshells
ERRORS_FILE=$(mktemp)
WARNINGS_FILE=$(mktemp)
CHECKED_FILE=$(mktemp)
echo "0" > "$ERRORS_FILE"
echo "0" > "$WARNINGS_FILE"
echo "0" > "$CHECKED_FILE"

cleanup() {
    rm -f "$ERRORS_FILE" "$WARNINGS_FILE" "$CHECKED_FILE" "$VALID_AGENTS_FILE" "$VALID_SKILLS_FILE" 2>/dev/null
}
trap cleanup EXIT

log_error() {
    echo -e "${RED}ERROR${NC}: $1"
    echo $(( $(cat "$ERRORS_FILE") + 1 )) > "$ERRORS_FILE"
}

log_warning() {
    echo -e "${YELLOW}WARNING${NC}: $1"
    echo $(( $(cat "$WARNINGS_FILE") + 1 )) > "$WARNINGS_FILE"
}

log_success() {
    if [[ "$QUIET" == "false" ]]; then
        echo -e "${GREEN}OK${NC}: $1"
    fi
}

log_info() {
    echo -e "${BLUE}INFO${NC}: $1"
}

increment_checked() {
    echo $(( $(cat "$CHECKED_FILE") + 1 )) > "$CHECKED_FILE"
}

echo "========================================"
echo "Validating .claude folder links"
echo "========================================"
echo ""
log_info "Project root: $PROJECT_ROOT"
log_info "Claude dir: $CLAUDE_DIR"
echo ""

# ----------------------------------------
# 1. Validate agent skill references
# ----------------------------------------
echo "--- Checking agent skill references ---"

if [[ -d "$CLAUDE_DIR/agents" ]]; then
    for agent_file in "$CLAUDE_DIR/agents"/*.md; do
        [[ -f "$agent_file" ]] || continue
        agent_name=$(basename "$agent_file")

        # Extract skills from YAML frontmatter
        skills_line=$(sed -n '/^---$/,/^---$/p' "$agent_file" | grep -E '^skills:' | head -1 || true)

        if [[ -n "$skills_line" ]]; then
            skills_value="${skills_line#skills:}"
            skills_value=$(echo "$skills_value" | tr ',' '\n' | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')

            while IFS= read -r skill; do
                [[ -z "$skill" ]] && continue
                increment_checked

                skill_dir="$CLAUDE_DIR/skills/$skill"
                skill_file="$CLAUDE_DIR/skills/$skill/SKILL.md"

                if [[ -d "$skill_dir" ]]; then
                    if [[ -f "$skill_file" ]]; then
                        log_success "agents/$agent_name -> skill '$skill'"
                    else
                        log_warning "agents/$agent_name -> skill '$skill' directory exists but missing SKILL.md"
                    fi
                else
                    log_error "agents/$agent_name -> skill '$skill' NOT FOUND (expected: skills/$skill/)"
                fi
            done <<< "$skills_value"
        fi
    done
else
    log_warning "No agents directory found at $CLAUDE_DIR/agents"
fi

echo ""

# ----------------------------------------
# 2. Validate relative markdown links in skills
# ----------------------------------------
echo "--- Checking relative markdown links in skills ---"

if [[ -d "$CLAUDE_DIR/skills" ]]; then
    while IFS= read -r md_file; do
        [[ -f "$md_file" ]] || continue
        file_dir=$(dirname "$md_file")
        rel_path="${md_file#$CLAUDE_DIR/}"

        # Extract markdown links: [text](link.md)
        links=$(grep -oE '\[([^]]+)\]\(([^)]+\.md)\)' "$md_file" 2>/dev/null || true)

        while IFS= read -r link_match; do
            [[ -z "$link_match" ]] && continue

            link_target=$(echo "$link_match" | sed -E 's/\[([^]]+)\]\(([^)]+)\)/\2/')

            # Skip URLs and anchors
            [[ "$link_target" =~ ^https?:// ]] && continue
            [[ "$link_target" =~ ^mailto: ]] && continue
            [[ "$link_target" =~ ^# ]] && continue

            link_target_no_anchor="${link_target%%#*}"
            increment_checked

            target_path="$file_dir/$link_target_no_anchor"

            if [[ -f "$target_path" ]]; then
                log_success "$rel_path -> '$link_target'"
            else
                log_error "$rel_path -> '$link_target' NOT FOUND"
            fi
        done <<< "$links"
    done < <(find "$CLAUDE_DIR/skills" -name "*.md" -type f)
else
    log_warning "No skills directory found at $CLAUDE_DIR/skills"
fi

echo ""

# ----------------------------------------
# 3. Validate relative markdown links in commands
# ----------------------------------------
echo "--- Checking relative markdown links in commands ---"

if [[ -d "$CLAUDE_DIR/commands" ]]; then
    while IFS= read -r md_file; do
        [[ -f "$md_file" ]] || continue
        file_dir=$(dirname "$md_file")
        rel_path="${md_file#$CLAUDE_DIR/}"

        links=$(grep -oE '\[([^]]+)\]\(([^)]+\.md)\)' "$md_file" 2>/dev/null || true)

        while IFS= read -r link_match; do
            [[ -z "$link_match" ]] && continue

            link_target=$(echo "$link_match" | sed -E 's/\[([^]]+)\]\(([^)]+)\)/\2/')

            [[ "$link_target" =~ ^https?:// ]] && continue
            [[ "$link_target" =~ ^mailto: ]] && continue
            [[ "$link_target" =~ ^# ]] && continue

            link_target_no_anchor="${link_target%%#*}"
            increment_checked

            target_path="$file_dir/$link_target_no_anchor"

            if [[ -f "$target_path" ]]; then
                log_success "$rel_path -> '$link_target'"
            else
                log_error "$rel_path -> '$link_target' NOT FOUND"
            fi
        done <<< "$links"
    done < <(find "$CLAUDE_DIR/commands" -name "*.md" -type f)
else
    log_warning "No commands directory found at $CLAUDE_DIR/commands"
fi

echo ""

# ----------------------------------------
# 4. Validate @filename references
# ----------------------------------------
echo "--- Checking @filename project references ---"

# Known dynamic references that are injected at runtime by hooks
# These are NOT static files - they are context-dependent and injected by inject-change-context.py
SKIP_DYNAMIC_REFS="proposal.md|tasks.md|research.md|state.md|research/model.md|research/backend.md|research/frontend.md"

while IFS= read -r md_file; do
    [[ -f "$md_file" ]] || continue
    rel_path="${md_file#$CLAUDE_DIR/}"

    # Only match `@path/to/file.ext` or `@FILENAME.md` patterns (must have file extension)
    # This excludes Java annotations like `@Component`, `@Reference`
    at_refs=$(grep -oE '`@[A-Za-z0-9_/-]+\.(md|json|yaml|yml|txt|sh)`' "$md_file" 2>/dev/null || true)

    while IFS= read -r at_ref; do
        [[ -z "$at_ref" ]] && continue

        ref_file="${at_ref#\`@}"
        ref_file="${ref_file%\`}"
        increment_checked

        # Skip known dynamic references that are injected by hooks
        if echo "$ref_file" | grep -qE "^(proposal|tasks|research|state)\.md$|^research/(model|backend|frontend)\.md$"; then
            log_success "$rel_path -> '@$ref_file' (dynamic, injected by hook)"
            continue
        fi

        target_path="$PROJECT_ROOT/$ref_file"

        if [[ -f "$target_path" ]]; then
            log_success "$rel_path -> '@$ref_file'"
        else
            log_error "$rel_path -> '@$ref_file' NOT FOUND (expected: $ref_file)"
        fi
    done <<< "$at_refs"
done < <(find "$CLAUDE_DIR" -name "*.md" -type f)

echo ""

# ----------------------------------------
# 5. Validate agent references in commands/skills
# ----------------------------------------
echo "--- Checking agent references ---"

# Build list of valid agent names (using temp file for bash 3.x compatibility)
VALID_AGENTS_FILE=$(mktemp)
if [[ -d "$CLAUDE_DIR/agents" ]]; then
    for agent_file in "$CLAUDE_DIR/agents"/*.md; do
        [[ -f "$agent_file" ]] || continue
        agent_name_from_file=$(sed -n '/^---$/,/^---$/p' "$agent_file" | grep -E '^name:' | head -1 | sed 's/name:[[:space:]]*//' || true)
        if [[ -n "$agent_name_from_file" ]]; then
            echo "$agent_name_from_file" >> "$VALID_AGENTS_FILE"
        fi
    done
fi

while IFS= read -r md_file; do
    [[ -f "$md_file" ]] || continue
    rel_path="${md_file#$CLAUDE_DIR/}"

    agent_refs=$(grep -oE '(Agent:|Delegate to|Use Agent:)[[:space:]]*`[^`]+`' "$md_file" 2>/dev/null || true)

    while IFS= read -r agent_ref; do
        [[ -z "$agent_ref" ]] && continue

        agent_name=$(echo "$agent_ref" | grep -oE '`[^`]+`' | tr -d '`' || true)
        [[ -z "$agent_name" ]] && continue
        increment_checked

        if grep -qx "$agent_name" "$VALID_AGENTS_FILE" 2>/dev/null; then
            log_success "$rel_path -> agent '$agent_name'"
        else
            log_error "$rel_path -> agent '$agent_name' NOT FOUND"
        fi
    done <<< "$agent_refs"
done < <(find "$CLAUDE_DIR" -name "*.md" -type f)

echo ""

# ----------------------------------------
# 6. Validate skill references in agents/commands
# ----------------------------------------
echo "--- Checking skill references in documentation ---"

# Build list of valid skill names from directories (using temp file for bash 3.x compatibility)
VALID_SKILLS_FILE=$(mktemp)
if [[ -d "$CLAUDE_DIR/skills" ]]; then
    for skill_dir in "$CLAUDE_DIR/skills"/*/; do
        [[ -d "$skill_dir" ]] || continue
        skill_name=$(basename "$skill_dir")
        echo "$skill_name" >> "$VALID_SKILLS_FILE"
    done
fi

# Check for `skill-name` patterns followed by "skill" word
while IFS= read -r md_file; do
    [[ -f "$md_file" ]] || continue
    rel_path="${md_file#$CLAUDE_DIR/}"

    # Look for patterns like `skill-name` skill or "skill-name" skill
    skill_refs=$(grep -oE '`[a-z][-a-z0-9]+`[[:space:]]+skill' "$md_file" 2>/dev/null || true)

    while IFS= read -r skill_ref; do
        [[ -z "$skill_ref" ]] && continue

        skill_name=$(echo "$skill_ref" | grep -oE '`[^`]+`' | tr -d '`' || true)
        [[ -z "$skill_name" ]] && continue
        increment_checked

        if grep -qx "$skill_name" "$VALID_SKILLS_FILE" 2>/dev/null; then
            log_success "$rel_path -> skill reference '$skill_name'"
        else
            log_error "$rel_path -> skill '$skill_name' NOT FOUND (valid skills: $(cat "$VALID_SKILLS_FILE" | tr '\n' ', ' | sed 's/,$//'))"
        fi
    done <<< "$skill_refs"
done < <(find "$CLAUDE_DIR" -name "*.md" -type f)

echo ""

# ----------------------------------------
# 7. Validate hook command references
# ----------------------------------------
echo "--- Checking hook command references ---"

# Function to extract and validate hook commands from a file
validate_hook_commands() {
    local md_file="$1"
    local rel_path="${md_file#$CLAUDE_DIR/}"

    # Extract command: lines from hooks sections
    # Patterns: command: "path" or command: 'path' or command: path
    local hook_commands=$(grep -E '^\s*command:\s*["\047]?(\$CLAUDE_PROJECT_DIR/)?\.?claude/' "$md_file" 2>/dev/null || true)

    while IFS= read -r cmd_line; do
        [[ -z "$cmd_line" ]] && continue

        # Extract the path, handling various formats:
        # command: "$CLAUDE_PROJECT_DIR/.claude/hooks/script.py"
        # command: ".claude/hooks/script.py"
        # command: $CLAUDE_PROJECT_DIR/.claude/hooks/script.py
        local cmd_path=$(echo "$cmd_line" | sed -E 's/.*command:[[:space:]]*["\047]?(\$CLAUDE_PROJECT_DIR\/)?//' | sed -E 's/["\047]?[[:space:]]*$//')

        [[ -z "$cmd_path" ]] && continue

        # Skip if it doesn't look like a .claude path
        [[ ! "$cmd_path" =~ ^\.?claude/ ]] && continue

        # Normalize path (remove leading dot if present)
        cmd_path="${cmd_path#.}"
        cmd_path="${cmd_path#/}"

        increment_checked

        local target_path="$PROJECT_ROOT/$cmd_path"

        if [[ -f "$target_path" ]]; then
            log_success "$rel_path -> hook command '$cmd_path'"
        else
            log_error "$rel_path -> hook command '$cmd_path' NOT FOUND (expected: $target_path)"
        fi
    done <<< "$hook_commands"
}

# Check hooks in skills
if [[ -d "$CLAUDE_DIR/skills" ]]; then
    while IFS= read -r md_file; do
        [[ -f "$md_file" ]] || continue
        validate_hook_commands "$md_file"
    done < <(find "$CLAUDE_DIR/skills" -name "*.md" -type f)
fi

# Check hooks in commands
if [[ -d "$CLAUDE_DIR/commands" ]]; then
    while IFS= read -r md_file; do
        [[ -f "$md_file" ]] || continue
        validate_hook_commands "$md_file"
    done < <(find "$CLAUDE_DIR/commands" -name "*.md" -type f)
fi

# Check hooks in agents
if [[ -d "$CLAUDE_DIR/agents" ]]; then
    while IFS= read -r md_file; do
        [[ -f "$md_file" ]] || continue
        validate_hook_commands "$md_file"
    done < <(find "$CLAUDE_DIR/agents" -name "*.md" -type f)
fi

# Check hooks in settings files
for settings_file in "$CLAUDE_DIR/settings.json" "$CLAUDE_DIR/settings.local.json" "$PROJECT_ROOT/.claude/settings.json"; do
    if [[ -f "$settings_file" ]]; then
        rel_path="${settings_file#$PROJECT_ROOT/}"

        # Extract command paths from JSON (handles both single and double quotes)
        hook_commands=$(grep -oE '"command"[[:space:]]*:[[:space:]]*"[^"]*"' "$settings_file" 2>/dev/null | sed 's/"command"[[:space:]]*:[[:space:]]*"//' | sed 's/"$//' || true)

        while IFS= read -r cmd_path; do
            [[ -z "$cmd_path" ]] && continue

            # Expand $CLAUDE_PROJECT_DIR
            cmd_path="${cmd_path/\$CLAUDE_PROJECT_DIR/$PROJECT_ROOT}"

            # Skip if not a .claude path
            [[ ! "$cmd_path" =~ \.claude/ ]] && continue

            increment_checked

            if [[ -f "$cmd_path" ]]; then
                log_success "$rel_path -> hook command '${cmd_path#$PROJECT_ROOT/}'"
            else
                log_error "$rel_path -> hook command '${cmd_path#$PROJECT_ROOT/}' NOT FOUND"
            fi
        done <<< "$hook_commands"
    fi
done

echo ""

# ----------------------------------------
# Summary
# ----------------------------------------
errors=$(cat "$ERRORS_FILE")
warnings=$(cat "$WARNINGS_FILE")
checked=$(cat "$CHECKED_FILE")

echo "========================================"
echo "Validation Summary"
echo "========================================"
echo "Project: $PROJECT_ROOT"
echo "Checked: $checked references"
echo -e "Errors:  ${RED}$errors${NC}"
echo -e "Warnings: ${YELLOW}$warnings${NC}"
echo ""

if [[ $errors -gt 0 ]]; then
    echo -e "${RED}FAILED${NC}: $errors broken link(s) found"
    exit 1
else
    echo -e "${GREEN}PASSED${NC}: All links are valid"
    exit 0
fi

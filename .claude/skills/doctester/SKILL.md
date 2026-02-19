---
name: doctester
description: Generates the judo-esm-fullstack template and runs file link validation tests. Use for testing template changes before committing.
argument-hint: [target-project-path]
user-invocable: true
model: sonnet
context: fork
agent: general-purpose
---

# Doctester

Test the JUDO ESM fullstack template and validate all file references in a target project.

**Target project**: `$0`

## Workflow

Execute these steps in order. If any step fails, fix the issue before proceeding.

### Step 1: Build Template

From the template repository root:

```bash
mvn clean install -DskipTests
```

### Step 2: Check for Orphan Files

Files removed from `fullstack-project.yaml` are NOT auto-deleted from target projects. Check for orphans:

```bash
cd $0
cat .generated-files 2>/dev/null | cut -d',' -f1 | while read f; do
  [ -f "$f" ] && echo "ORPHAN: $f"
done
```

**IMPORTANT: Do NOT delete orphan files.** They may be intentionally kept by the user.

### Step 3: Generate

Get the local SNAPSHOT version from pom.xml and update judo-version.properties:

```bash
cd $0
SNAPSHOT_VERSION=$(grep -oP '<revision>\K[^<]+' ./pom.xml)
echo "judo-esm-fullstack-project-template-version=${SNAPSHOT_VERSION}" > application/judo-version.properties

# Generate with ignore-checksums flag
./judo.sh generate-root -i
```

### Step 4: Validate Links

```bash
bash ./.claude/skills/doctester/validate-links.sh $0
```

Add `--quiet` flag to show only errors.

### Step 5: Validate Generated Files

Verify that all files defined in `fullstack-project.yaml` are actually generated in the target project:

```bash
# Extract expected paths from fullstack-project.yaml and check each exists
TEMPLATE_DIR=$(pwd)
cd $0
grep "pathExpression:" "$TEMPLATE_DIR/judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml" | \
  sed "s/.*pathExpression: *[\"']\\([^\"']*\\)[\"'].*/\\1/" | \
  while read -r path; do
    if [ ! -f "$path" ]; then
      # Check if it's conditionally generated (may be intentionally missing)
      echo "MISSING: $path"
    fi
  done
```

**Note**: Some files have `conditionExpression` (e.g., `#shouldGenerateAgentCli()`) and are only generated when specific conditions are met. Check the target project's configuration if a file appears to be missing.

## Validation Checks

| Check | Pattern | Valid When |
|-------|---------|------------|
| Skill references | `skills:` in YAML frontmatter | Skill directory exists with SKILL.md |
| Relative links | `[text](file.md)` | Target file exists relative to source |
| @filename refs | `` `@path/to/file` `` | File exists at project root |
| Agent refs | `` Agent: `name` `` | Agent exists in agents/*.md |
| Hook commands | `command: ".claude/hooks/..."` | Hook script exists at specified path |

## Error Resolution

| Error | Fix |
|-------|-----|
| `skill 'X' NOT FOUND` | Search `.hbs` templates for old skill name, update to current |
| `'file.md' NOT FOUND` | File renamed/moved - update link in source `.hbs` template |
| `ORPHAN: path/file` | Orphan - may be intentionally kept by user. Do NOT delete automatically. |
| `MISSING: path/file` | File not generated - check `conditionExpression` in `fullstack-project.yaml`, or verify template exists |
| `hook command 'X' NOT FOUND` | Hook script missing - create at `.claude/hooks/` or fix path in frontmatter/settings |

## Report Format

```markdown
## Doctester Results

**Template version**: [from pom.xml]
**Target project**: $0
**Validation**: PASSED/FAILED

### Summary
- References checked: [count]
- Errors: [count]

### Errors (if any)
[List each error with source file and broken reference]

### Actions Taken
[List any fixes applied to templates]
```

---
name: doctester
description: Generates the judo-esm-fullstack template and runs file link validation tests. Use for testing template changes before committing.
argument-hint: [target-project-path]
disable-model-invocation: false
user-invocable: true
model: inherit
context: fork
agent: general-purpose
---

# Doctester

## Purpose

Test the JUDO ESM fullstack template generation pipeline and validate all file references in a target project. This skill ensures that `.hbs` template changes produce valid, correctly-linked output before committing.

## Instructions

Execute the following workflow in order. If any step fails, fix the issue before proceeding.

### Step 1: Build Template

Build the template project to install the JAR to the local Maven repository:

```bash
cd /home/botond/judo-ng/template/judo-esm-fullstack-project-template
mvn clean install -DskipTests
```

### Step 2: Prepare Target Project

**Remove residual files** - Check for orphaned files from previous generation and delete them:
```bash
cd /path/to/target-project
# List files that exist but are no longer in fullstack-project.yaml
cat .generated-files | cut -d',' -f1 | while read f; do
  grep -q "pathExpression.*$f" /path/to/fullstack-project.yaml || echo "ORPHAN: $f"
done
```

### Step 3: Generate

Run the generator with SNAPSHOT version override (no need to edit properties files):

```bash
cd /path/to/target-project

# Basic: Override fullstack template version
./judo.sh generate-root -Djudo-esm-fullstack-project-template-version=1.0.0-SNAPSHOT

# Full: Also override model CLI version (when testing judo-model-cli changes)
./judo.sh generate-root \
  -Djudo-esm-fullstack-project-template-version=1.0.0-SNAPSHOT \
  -Djudo-model-cli-version=1.1.0-SNAPSHOT
```

**Note**: Using `-D` command-line overrides is preferred over editing `judo-version.properties` because:
- No risk of accidentally committing SNAPSHOT versions
- No need to remember to revert changes
- Clear which versions are being tested in the command itself

### Step 4: Validate

Run the validation script:

```bash
bash /home/botond/judo-ng/template/judo-esm-fullstack-project-template/.claude/skills/doctester/validate-links.sh /path/to/target-project
```

Use `--quiet` flag to show only errors and summary.

## Validation Checks

The validation script (`validate-links.sh`) checks:

| Check | Pattern | Valid When |
|-------|---------|------------|
| Agent skill references | `skills:` in YAML frontmatter | Skill directory exists with SKILL.md |
| Relative markdown links | `[text](file.md)` | Target file exists relative to source |
| @filename references | `` `@path/to/file.ext` `` | File exists at project root |
| Agent references | `` Agent: `name` `` | Agent name in agents/*.md frontmatter |
| Skill references | `` `skill-name` skill `` | Skill directory exists |

## Residual Files Warning

**CRITICAL**: Removing a template from `fullstack-project.yaml` does NOT delete the previously generated file.

Before running `generate-root`, manually remove any files that:
- Were renamed (old name still exists)
- Were deleted from `fullstack-project.yaml`
- Are listed in `.generated-files` but not in `fullstack-project.yaml`

Common orphans from recent changes:
- `.claude/agents/judo-agent-documentation.md` (deleted)
- `.claude/agents/judo-model-cli-operator.md` → renamed to `judo-model-designer.md`
- `.claude/agents/judo-backend-development.md` → renamed to `judo-backend-developer.md`
- `.claude/agents/judo-frontend-development.md` → renamed to `judo-frontend-developer.md`
- `.claude/agents/judo-model-development.md` (deleted)

## Source of Truth

`fullstack-project.yaml` at `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` defines all generated files:

```yaml
templates:
  # Always generated
  - name: .claude/agents/judo-backend-developer.md
    pathExpression: "'.claude/agents/judo-backend-developer.md'"
    templateName: .claude/agents/judo-backend-developer.md.hbs
    actorTypeBased: false

  # Conditionally generated (requires generateAgentCli=true in generator-parameter.properties)
  - name: .claude/skills/judo-model-cli/SKILL.md
    pathExpression: "'.claude/skills/judo-model-cli/SKILL.md'"
    templateName: .claude/skills/judo-model-cli/SKILL.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

Consult this file to understand:
- What files should be generated
- Which templates produce which outputs
- Conditional generation requirements

## Error Resolution

### Old Agent/Skill Names
```
ERROR: agents/judo-model-designer.md -> skill 'old-skill-name' NOT FOUND
```
**Action**: Search `.hbs` templates for the old name. Replace with the current name.

### Missing Linked Files
```
ERROR: skills/judo-backend-docs/SKILL.md -> 'file.md' NOT FOUND
```
**Action**: Check if the file was renamed or moved. Update the link in the source `.hbs` template.

### Invalid Skill References
```
ERROR: skills/some-skill/SKILL.md -> skill 'nonexistent-skill' NOT FOUND
```
**Action**: The reference is incorrect. Check the `docLink` helper call in the source template and fix the path.

## Report Format

After completing validation, report results as:

```markdown
## Doctester Results

**Template version**: [from pom.xml]
**Target project**: [path]
**Validation**: PASSED/FAILED

### Summary
- References checked: [count]
- Errors: [count]
- Warnings: [count]

### Errors (if any)
[List each error with source file and broken reference]

### Actions Taken
[List any fixes applied to templates]
```

## Files

- `SKILL.md` - This instruction file
- `validate-links.sh` - Validation script (portable, runs from any location)

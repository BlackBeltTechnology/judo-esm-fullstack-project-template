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

Delete any orphaned files before regenerating.

### Step 3: Generate

Run from template repository root (version is extracted automatically):

```bash
cd $0 && ./judo.sh generate-root -Djudo-esm-fullstack-project-template-version=$(grep -oP '<revision>\K[^<]+' ./pom.xml)
```

### Step 4: Validate

```bash
bash ./.claude/skills/doctester/validate-links.sh $0
```

Add `--quiet` flag to show only errors.

## Validation Checks

| Check | Pattern | Valid When |
|-------|---------|------------|
| Skill references | `skills:` in YAML frontmatter | Skill directory exists with SKILL.md |
| Relative links | `[text](file.md)` | Target file exists relative to source |
| @filename refs | `` `@path/to/file` `` | File exists at project root |
| Agent refs | `` Agent: `name` `` | Agent exists in agents/*.md |

## Error Resolution

| Error | Fix |
|-------|-----|
| `skill 'X' NOT FOUND` | Search `.hbs` templates for old skill name, update to current |
| `'file.md' NOT FOUND` | File renamed/moved - update link in source `.hbs` template |
| `ORPHAN: path/file` | Delete the orphaned file from target project |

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

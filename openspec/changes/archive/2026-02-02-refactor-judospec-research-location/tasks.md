## 1. Create New Directory Structure

- [x] 1.1 Create `.claude/commands/judospec/` directory in template resources
- [x] 1.2 Create `.claude/scripts/` directory in template resources (if not exists)

## 2. Move and Rename Files

- [x] 2.1 Copy `skills/judospec-research/SKILL.md.hbs` to `commands/judospec/research.md.hbs`
- [x] 2.2 Copy `skills/judospec-research/script.py.hbs` to `scripts/add-spec.py.hbs`
- [x] 2.3 Delete `skills/judospec-research/` directory

## 3. Update research.md Content

- [x] 3.1 Update frontmatter: add `name: research`
- [x] 3.2 Update script invocation path from `script.py` to `.claude/scripts/add-spec.py`

## 4. Update Template Registry

- [x] 4.1 Update `fullstack-project.yaml` to remove old `skills/judospec-research/SKILL.md.hbs` entry
- [x] 4.2 Update `fullstack-project.yaml` to remove old `skills/judospec-research/script.py.hbs` entry
- [x] 4.3 Add new `commands/judospec/research.md.hbs` entry to `fullstack-project.yaml`
- [x] 4.4 Add new `scripts/add-spec.py.hbs` entry to `fullstack-project.yaml`

## 5. Update References

- [x] 5.1 Search codebase for references to `skills/judospec-research` and update paths
- [x] 5.2 Update main spec at `openspec/specs/research-command/spec.md` with new paths

## 6. Verification

- [ ] 6.1 Run `mvn clean install` to build the template
- [ ] 6.2 Verify generated files exist at new paths in consumer project
- [ ] 6.3 Test `/judospec:research` command works with new structure

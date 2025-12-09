<!-- OPENSPEC:START -->
# OpenSpec Instructions

These instructions are for AI assistants working in this project.

Always open `@/openspec/AGENTS.md` when the request:
- Mentions planning or proposals (words like proposal, spec, change, plan)
- Introduces new capabilities, breaking changes, architecture shifts, or big performance/security work
- Sounds ambiguous and you need the authoritative spec before coding

Use `@/openspec/AGENTS.md` to learn:
- How to create and apply change proposals
- Spec format and conventions
- Project structure and guidelines

Keep this managed block so 'openspec update' can refresh the instructions.

<!-- OPENSPEC:END -->

# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

**Please read `AGENTS.md` for complete project guidance.**

`AGENTS.md` contains comprehensive information for AI coding assistants working in this repository:

- Project overview and architecture
- Tech stack and project structure
- Build commands and Maven profiles
- Development workflow for templates and helpers
- Common tasks and troubleshooting
- Template variables and Handlebars syntax
- Git workflow and best practices

## Quick Reference

### This Repository
**JUDO ESM Fullstack Project Template** - A Maven-based code generation archetype that produces complete fullstack JUDO applications.

**Key point**: This is the **template source**, not a consumer application.

### Build Commands
```bash
# Full build
mvn clean install

# Run tests
mvn clean test

# Build specific module
cd judo-esm-fullstack-project-template-common && mvn clean install
```

### Key Files
- `AGENTS.md` - Complete AI assistant guide (this is the main document)
- `README.adoc` - User-facing documentation with usage examples
- `CONTRIBUTING.adoc` - Contribution guidelines and workflow
- `judo-esm-fullstack-project-template-root/src/main/resources/` - Template files (`.hbs`)
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Template registry

### Template Development
1. Edit `.hbs` files in `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Register new templates in `fullstack-project.yaml`
3. Build: `mvn clean install`
4. Test with consumer project

### Helper Class Development
1. Edit `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`
2. Methods must be `public static` with `@TemplateHelper` annotation
3. Build common module, then root module

---

**For complete information, see `AGENTS.md`**

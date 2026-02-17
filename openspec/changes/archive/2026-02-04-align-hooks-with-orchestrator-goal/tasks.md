## 1. Fix Hook Output Streams

- [x] 1.1 In `format-agent-decision.py.hbs`, change line 135 from `file=sys.stderr` to `file=sys.stdout`
- [x] 1.2 Add `judo-research-summarizer` to AGENT_ARTIFACTS map with value `"research.md"`

## 2. Fix Logger Session File Pattern

- [x] 2.1 In `agent-logger.py.hbs`, change line 88 glob pattern from `"chat_*.jsonl"` to `"*.jsonl"`

## 3. Update XML Delegation Rule

- [x] 3.1 Add "Agent Responsibility" section to `xml-rule.md.hbs` stating agents MUST output XML themselves
- [x] 3.2 Add "Output Stream" section specifying XML goes to stdout, stderr reserved for errors

## 4. Create Research Summarizer Agent

- [x] 4.1 Use `/docwriter` skill to create `judo-research-summarizer.md.hbs` subagent with:
  - name: `judo-research-summarizer`
  - description: "Aggregates domain research files (model, backend, frontend) into a unified research.md summary"
  - tools: `Read, Write, Glob`
  - disallowedTools: `[Edit, Task]`
  - model: `sonnet`
  - PostToolUse hook: `agent-logger.py`
  - SubagentStop hook: `format-agent-decision.py`
  - Include `@.claude/rules/xml-rule.md` reference
  - Include XML output examples for success and error cases

## 5. Update Research Command

- [x] 5.1 Add `disallowedTools: [Read, Write, Edit]` to `research.md.hbs` frontmatter
- [x] 5.2 Update Task Management Protocol section to use 8 tasks instead of 10 (remove aggregation and state update tasks)
- [x] 5.3 Update Step 7 (spawn researchers) to use `@` file reference syntax in prompts:
  - model-researcher: topic + output path only
  - backend-researcher: topic + output path + `@research/model.md`
  - frontend-researcher: topic + output path + `@research/model.md`
- [x] 5.4 Replace Step 9 (aggregation) with "Spawn research-summarizer" step that passes only domain file `@` references
- [x] 5.5 Remove direct file reading/writing from orchestrator instructions (rely on subagent delegation)

## 6. Validate Template Generation

- [x] 6.1 Run `/doctester` skill to generate template and validate all file links
- [x] 6.2 Verify generated `.claude/hooks/decisions/format-agent-decision.py` outputs to stdout
- [x] 6.3 Verify generated `.claude/hooks/logging/agent-logger.py` uses `*.jsonl` pattern
- [x] 6.4 Verify generated `.claude/agents/judo-research-summarizer.md` exists with correct structure
- [x] 6.5 Verify generated `.claude/commands/judospec/research.md` has `disallowedTools` in frontmatter

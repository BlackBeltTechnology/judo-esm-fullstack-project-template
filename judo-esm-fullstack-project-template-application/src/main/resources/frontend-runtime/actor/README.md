# JUDO UI Demo Application

Demo application showcasing the complete JUDO UI runtime architecture.

## Features

- Model selector for all 8 example models
- Runtime model switching
- OIDC authentication flow (configurable provider)
- Custom operation handlers for DebateTest operations
- Development tools panel for debugging
- Theme support (light/dark)

## Getting Started

### Prerequisites

- Node.js 22+
- pnpm 10+

### Installation

```bash
# From the monorepo root
pnpm install

# Build dependencies
pnpm build

# Copy example models to public folder
cd apps/demo
pnpm copy-models
```

### Development

```bash
# Start development server
pnpm dev
```

Open [http://localhost:5173](http://localhost:5173) to view the app.

### Testing

```bash
# Run tests
pnpm test

# Run tests with coverage
pnpm test:coverage
```

## Configuration

Environment variables can be set in `.env.local`:

```env
VITE_OIDC_ISSUER=http://localhost:8080
VITE_OIDC_CLIENT_ID=judo-demo
VITE_API_BASE_URL=http://localhost:3000/api
```

## Example Models

The demo app supports switching between these models:

| Model                    | Description                                    |
| ------------------------ | ---------------------------------------------- |
| SimpleOrderManagement    | Basic order management with Customer actor     |
| DebateTest               | Recursive Pro/Con hierarchy, voting operations |
| CardsAndLabelsTest       | TabController, Frame, cards, complex layouts   |
| CRUDActionsTest          | Full action type coverage                      |
| OperationParametersTest  | Operation I/O types                            |
| RelationTest             | All RelationKind variants                      |
| ApplicationSelectionTest | Multi-actor navigation                         |
| ActionGroupTest          | Action group configurations                    |

## Custom Operation Handlers

The demo includes custom handlers for DebateTest operations:

- `voteUp` - Increments vote count
- `voteDown` - Decrements vote count
- `createArgument` - Creates a new argument

These demonstrate how to register custom operation handlers.

---

## 🧪 Quick Guides

### Adding a Custom Action Handler (Hook Factory Pattern)

Action handlers are **hook factories** - functions that return handler functions. This enables full React hook access!

Create `src/bundles/custom-handlers.ts`:

```typescript
import type { BundleActivator, BundleContext } from "@pandino/pandino-api";
import { ACTION_HANDLER_FACTORY } from "@judo/model-api";
import type { Action, ActionContext, ActionHandlerHook } from "@judo/actions";
import { useNotification } from "@judo/notifications";
import { useDialog } from "@judo/dialogs";
import { useLoading } from "@judo/loading";

// 1. Define your hook factory - receives the Action model element
const useVoteUpHandler: ActionHandlerHook = (action: Action) => {
	// ✅ You can use ANY React hooks here!
	const { showSuccess, showError } = useNotification();
	const { confirm } = useDialog();
	const { withLoading } = useLoading();

	// Return the actual handler function
	return async (ctx: ActionContext) => {
		const confirmed = await confirm({
			title: "Confirm Vote",
			message: `Vote up on "${ctx.transfer?.title}"?`,
		});

		if (!confirmed) return;

		await withLoading(async () => {
			// Simulate API call
			await new Promise((resolve) => setTimeout(resolve, 500));

			const newVotes = (ctx.transfer?.votes ?? 0) + 1;
			console.log(`Voted up: ${ctx.transfer?.title} → ${newVotes} votes`);

			showSuccess(`${action.label ?? "Vote"} completed! Now at ${newVotes} votes`);
		});
	};
};

// 2. Create activator to register the hook factory
export class CustomHandlersActivator implements BundleActivator {
	private registrations: any[] = [];

	async start(context: BundleContext): Promise<void> {
		// Register by sourceId (action's xmi:id) to override specific action
		this.registrations.push(
			context.registerService(ACTION_HANDLER_FACTORY, useVoteUpHandler, {
				sourceId: "debate-vote-up-action", // Find this in Dev Tools → Model
			})
		);

		// Or register by actionType to handle ALL actions of that type
		// this.registrations.push(
		//   context.registerService(ACTION_HANDLER_FACTORY, useMyOperationHandler, {
		//     actionType: 'ui:CallOperationActionDefinition',
		//     operationName: 'myOperation', // Additional filter
		//   })
		// );
	}

	async stop(): Promise<void> {
		this.registrations.forEach((reg) => reg.unregister());
		this.registrations = [];
	}
}
```

**Key points:**

- Hook factories receive the `Action` model element (with `actionDefinition`, `label`, etc.)
- Return an async handler function that receives `ActionContext` (with `transfer`, `selectedRows`, etc.)
- Use `useNotification()`, `useDialog()`, `useLoading()` and any other React hooks!
- Register by `sourceId` to override a specific action, or by `actionType` for all actions of that type

Edit the handler code → save → updates reflect in browser! ⚡

### Adding a Component Override

Create `src/bundles/custom-components.tsx`:

```typescript
import type { BundleActivator, BundleContext } from '@pandino/pandino-api';
import { COMPONENT_OVERRIDE_SERVICE_ID } from '@judo/components';
import type { ComponentOverrideService } from '@judo/model-api';

// Custom input that adds a prefix
function PrefixedTextInput({ element, value, onChange, ...props }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
      <span style={{ fontWeight: 'bold' }}>PREFIX:</span>
      <input
        value={value ?? ''}
        onChange={(e) => onChange?.(e.target.value)}
        style={{ flex: 1, padding: 8 }}
        {...props}
      />
    </div>
  );
}

export class CustomComponentsActivator implements BundleActivator {
  private cleanup?: () => void;

  async start(context: BundleContext): Promise<void> {
    // Get the override service
    const ref = context.getServiceReference<ComponentOverrideService>(COMPONENT_OVERRIDE_SERVICE_ID);
    const service = ref ? context.getService(ref) : null;

    if (service) {
      // Register override by sourceId (highest priority)
      this.cleanup = service.register({
        sourceId: 'customer-name-input', // Target specific element
        component: PrefixedTextInput,
      });

      // Or by element type (applies to all TextInput elements)
      // this.cleanup = service.register({
      //   elementType: 'TextInput',
      //   component: PrefixedTextInput,
      // });
    }
  }

  async stop(): Promise<void> {
    this.cleanup?.();
  }
}
```

Then add to `src/bundles/index.ts`:

```typescript
import { CustomOperationsActivator } from "./custom-operations";
import { CustomComponentsActivator } from "./custom-components";

export const activators = [new CustomOperationsActivator(), new CustomComponentsActivator()];
```

### Override Priority

| Priority    | Target          | Example                   | Use Case                                |
| ----------- | --------------- | ------------------------- | --------------------------------------- |
| 1 (highest) | `sourceId`      | `'customer-name-input'`   | Override one specific element           |
| 2           | `elementType`   | `'TextInput'`             | Override all inputs of a type           |
| 3 (lowest)  | `containerType` | `PageContainerType.TABLE` | Override all elements in container type |

### Tips for Experimentation

1. **Find element sourceId**: Open Dev Tools → Model Tab → browse pages → find element IDs
2. **Hot reload**: Edit handler/component code → save → changes apply instantly
3. **Console logging**: Add `console.log` in handlers to trace execution
4. **Switch models**: Use the model selector to test with different data structures

---

## License

MIT

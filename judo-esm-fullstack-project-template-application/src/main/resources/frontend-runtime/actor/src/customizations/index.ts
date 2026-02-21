/**
 * Customizations entry point for the demo application.
 *
 * This file demonstrates how to use the @judo/codegen generated
 * `createCustomizations()` factory to wire up type-safe extensibility
 * overrides for the ActionGroupTest model (God actor).
 *
 * The factory maps human-readable page/action/element names to internal
 * sourceIds automatically — developers never see or handle xmi:id values.
 */

import type { CustomizationsConfig } from "@judo/model-api";
import { createCustomizations } from "../generated/customizations";

/**
 * Build the customizations config using the generated type-safe factory.
 *
 * The `createCustomizations()` function provides:
 * - Compile-time validation of page/action/element names
 * - IDE autocompletion for all available customization points
 * - Automatic name → sourceId resolution (xmi:id values hidden from developers)
 */
export function buildCustomizations(): CustomizationsConfig {
	return createCustomizations({
		// ----------------------------------------------------------------
		// Page customization bundles
		// Key: Human-readable page identifier from the model (NOT a sourceId)
		// Value: Bundle with actions, visualProperties, typeaheadProviders
		// ----------------------------------------------------------------
		pages: {},

		// ----------------------------------------------------------------
		// Custom component implementations
		// Key: Component identifier (matches customImplementation="true" elements)
		// Value: React component implementing CustomComponentProps
		// ----------------------------------------------------------------
		components: {},
	});
}

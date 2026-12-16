/**
 * Overrides for this actor's runtime frontend. `createCustomizations()` is generated from the model: it takes
 * page, action and element names and resolves them to the model's ids, so a wrong name fails to compile.
 */

import type { CustomizationsConfig } from "@judo/model-api";
import { createCustomizations } from "../generated/customizations";

export function buildCustomizations(): CustomizationsConfig {
	return createCustomizations({});
}

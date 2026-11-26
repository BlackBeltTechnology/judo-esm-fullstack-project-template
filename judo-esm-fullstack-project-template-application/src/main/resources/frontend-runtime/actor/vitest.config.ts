import { defineConfig } from "vitest/config";

export default defineConfig({
	test: {
		name: "demo",
		environment: "jsdom",
		include: ["src/**/*.test.{ts,tsx}", "tests/**/*.test.{ts,tsx}"],
		coverage: {
			provider: "v8",
			reporter: ["text", "json", "html"],
			include: ["src/**/*.{ts,tsx}"],
			exclude: ["src/**/*.test.{ts,tsx}", "src/main.tsx", "src/vite-env.d.ts"],
		},
		globals: true,
		setupFiles: ["./tests/setup.ts"],
	},
});

import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
	plugins: [react()],
	server: {
		port: 5173,
		proxy: {
			"/api": {
				target: "https://tatami-tests.judo.technology",
				changeOrigin: true,
				secure: true,
			},
		},
	},
	build: {
		// Target modern browsers only — skip all syntax lowering
		target: "esnext",
		// Skip gzip size computation — it's just for reporting, not actual compression
		reportCompressedSize: false,
		// No module preload polyfill needed for modern browsers
		modulePreload: { polyfill: false },
		// Suppress chunk size warnings (our vendor chunks are large by design)
		chunkSizeWarningLimit: 1000,
		rollupOptions: {
			treeshake: {
				// Assume externals are pure unless they declare otherwise
				moduleSideEffects: "no-external",
				// Assume getters don't have side effects for deeper elimination
				propertyReadSideEffects: false,
				// Allow Rolldown to remove unused React HOC wrappers
				manualPureFunctions: [
					"React.memo",
					"React.forwardRef",
					"React.createContext",
					"memo",
					"forwardRef",
					"createContext",
					"React.lazy",
					"lazy",
				],
			},
			output: {
				// Rolldown's advancedChunks replaces manualChunks for better perf
				advancedChunks: {
					groups: [
						{
							name: "vendor-react",
							test: /[\\/]node_modules[\\/](react|react-dom|react-router|scheduler)[\\/]/,
						},
						{
							name: "vendor-mui",
							test: /[\\/]node_modules[\\/](@mui|@emotion)[\\/]/,
						},
					],
				},
			},
		},
	},
});

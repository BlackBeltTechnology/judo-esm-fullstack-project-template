/// <reference types="vite/client" />

interface ImportMetaEnv {
	readonly VITE_OIDC_ISSUER: string;
	readonly VITE_OIDC_CLIENT_ID: string;
	/**
	 * Backend base URL override. Named to match the React frontend so one deployment-level variable
	 * configures either frontend.
	 */
	readonly VITE_API_DEFAULT_BASE_URL: string;
	/** Development server port override. */
	readonly VITE_DEV_SERVER_PORT: string;
}

interface ImportMeta {
	readonly env: ImportMetaEnv;
}

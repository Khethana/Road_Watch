const metaEnv = (import.meta as unknown as { env: Record<string, string | undefined> }).env;

export const ENV = {
  APP_NAME: metaEnv.VITE_APP_NAME as string,
  API_BASE_URL: metaEnv.VITE_API_BASE_URL as string,
  MAP_DEFAULT_LAT: Number(metaEnv.VITE_MAP_DEFAULT_LAT),
  MAP_DEFAULT_LNG: Number(metaEnv.VITE_MAP_DEFAULT_LNG),
  MAP_DEFAULT_ZOOM: Number(metaEnv.VITE_MAP_DEFAULT_ZOOM),
  MAP_TILE_URL: metaEnv.VITE_MAP_TILE_URL as string,
  MAP_TILE_URL_LIGHT: metaEnv.VITE_MAP_TILE_URL_LIGHT as string,
  MOCK_DELAY_MIN: Number(metaEnv.VITE_MOCK_API_DELAY_MIN),
  MOCK_DELAY_MAX: Number(metaEnv.VITE_MOCK_API_DELAY_MAX),
  ENABLE_MOCK: metaEnv.VITE_ENABLE_MOCK_API === 'true',
  TOAST_DURATION: Number(metaEnv.VITE_TOAST_DURATION),
  PAGE_SIZE: Number(metaEnv.VITE_DEFAULT_PAGE_SIZE),
  AUTH_KEY: metaEnv.VITE_AUTH_STORAGE_KEY as string,
  THEME_KEY: metaEnv.VITE_THEME_STORAGE_KEY as string,
  FIREBASE: {
    API_KEY: metaEnv.VITE_FIREBASE_API_KEY as string,
    AUTH_DOMAIN: metaEnv.VITE_FIREBASE_AUTH_DOMAIN as string,
    PROJECT_ID: metaEnv.VITE_FIREBASE_PROJECT_ID as string,
    STORAGE_BUCKET: metaEnv.VITE_FIREBASE_STORAGE_BUCKET as string,
    MESSAGING_SENDER_ID: metaEnv.VITE_FIREBASE_MESSAGING_SENDER_ID as string,
    APP_ID: metaEnv.VITE_FIREBASE_APP_ID as string,
  },
} as const;

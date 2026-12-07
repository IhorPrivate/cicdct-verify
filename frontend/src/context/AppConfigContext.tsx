import { createContext, useContext, useMemo, type ReactNode } from 'react';
import { createHttpClient, type HttpClient } from '../services/httpClient';

/** General parameters injected once for the whole app. */
export interface AppConfig {
  apiBaseUrl: string;
  httpClient: HttpClient;
}

const AppConfigContext = createContext<AppConfig | null>(null);

interface AppConfigProviderProps {
  apiBaseUrl?: string;
  children: ReactNode;
}

export function AppConfigProvider({ apiBaseUrl = '/api', children }: AppConfigProviderProps) {
  const value = useMemo<AppConfig>(
    () => ({ apiBaseUrl, httpClient: createHttpClient(apiBaseUrl) }),
    [apiBaseUrl],
  );
  return <AppConfigContext.Provider value={value}>{children}</AppConfigContext.Provider>;
}

/** Reads the app configuration; throws when used outside AppConfigProvider. */
export function useAppConfig(): AppConfig {
  const config = useContext(AppConfigContext);
  if (config === null) {
    throw new Error('useAppConfig must be used inside AppConfigProvider');
  }
  return config;
}

import type { ModelInfo } from '../models/incident';
import type { HttpClient } from './httpClient';

/** Calls the backend model endpoint. */
export interface ModelService {
  get(): Promise<ModelInfo>;
}

export function createModelService(client: HttpClient): ModelService {
  return {
    get: () => client.get<ModelInfo>('/model'),
  };
}

import type { Incident, IncidentRequest } from '../models/incident';
import type { HttpClient } from './httpClient';

/** Calls the backend incident endpoints. */
export interface IncidentService {
  list(): Promise<Incident[]>;
  create(request: IncidentRequest): Promise<Incident>;
  remove(id: number): Promise<void>;
}

export function createIncidentService(client: HttpClient): IncidentService {
  return {
    list: () => client.get<Incident[]>('/incidents'),
    create: (request) => client.post<Incident>('/incidents', request),
    remove: (id) => client.delete(`/incidents/${id}`),
  };
}

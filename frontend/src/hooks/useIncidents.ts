import { useCallback, useEffect, useMemo, useState } from 'react';
import { useAppConfig } from '../context/AppConfigContext';
import type { Incident, IncidentRequest, IncidentView } from '../models/incident';
import { errorMessage } from '../services/httpClient';
import { createIncidentService } from '../services/incidentService';
import { toIncidentView } from '../utils/format';

export interface UseIncidents {
  items: IncidentView[];
  loading: boolean;
  isEmpty: boolean;
  deletingId: number | null;
  error: string | null;
  create: (request: IncidentRequest) => Promise<boolean>;
  remove: (id: number) => Promise<void>;
  dismissError: () => void;
}

/** Holds the incident list and its create / delete operations. */
export function useIncidents(): UseIncidents {
  const { httpClient } = useAppConfig();
  const service = useMemo(() => createIncidentService(httpClient), [httpClient]);

  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [loading, setLoading] = useState(true);
  const [loaded, setLoaded] = useState(false);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setLoaded(false);
    service
      .list()
      .then((list) => {
        if (active) {
          setIncidents(list);
          setLoaded(true);
          setError(null);
        }
      })
      .catch((e: unknown) => {
        if (active) setError(errorMessage(e, 'Could not load incidents.'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [service]);

  const create = useCallback(
    async (request: IncidentRequest): Promise<boolean> => {
      try {
        const created = await service.create(request);
        setIncidents((current) => [created, ...current]);
        setError(null);
        return true;
      } catch (e: unknown) {
        setError(errorMessage(e, 'Could not create the incident.'));
        return false;
      }
    },
    [service],
  );

  const remove = useCallback(
    async (id: number): Promise<void> => {
      setDeletingId(id);
      try {
        await service.remove(id);
        setIncidents((current) => current.filter((incident) => incident.id !== id));
        setError(null);
      } catch (e: unknown) {
        setError(errorMessage(e, 'Could not delete the incident.'));
      } finally {
        setDeletingId(null);
      }
    },
    [service],
  );

  const dismissError = useCallback(() => setError(null), []);

  const items = useMemo(() => incidents.map(toIncidentView), [incidents]);

  return {
    items,
    loading,
    isEmpty: !loading && loaded && items.length === 0,
    deletingId,
    error,
    create,
    remove,
    dismissError,
  };
}

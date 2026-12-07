import { useEffect, useMemo, useState } from 'react';
import { useAppConfig } from '../context/AppConfigContext';
import type { ModelBadgeView, ModelInfo } from '../models/incident';
import { createModelService } from '../services/modelService';
import { formatPercent } from '../utils/format';

type ModelState = { status: 'loading' } | { status: 'ready'; info: ModelInfo } | { status: 'unavailable' };

/** Loads the model version and accuracy for the header badge. */
export function useModelInfo(): ModelBadgeView {
  const { httpClient } = useAppConfig();
  const service = useMemo(() => createModelService(httpClient), [httpClient]);
  const [state, setState] = useState<ModelState>({ status: 'loading' });

  useEffect(() => {
    let active = true;
    service
      .get()
      .then((info) => {
        if (active) setState({ status: 'ready', info });
      })
      .catch(() => {
        if (active) setState({ status: 'unavailable' });
      });
    return () => {
      active = false;
    };
  }, [service]);

  return useMemo<ModelBadgeView>(() => {
    switch (state.status) {
      case 'loading':
        return { available: false, text: 'Loading model…' };
      case 'ready':
        return {
          available: true,
          text: `Model ${state.info.modelVersion} · accuracy ${formatPercent(state.info.accuracy)}`,
        };
      case 'unavailable':
        return { available: false, text: 'Model unavailable' };
    }
  }, [state]);
}

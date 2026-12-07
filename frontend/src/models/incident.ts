/** Categories the classifier can return, plus the fallback used when the ai-service is down. */
export const CATEGORIES = ['DATABASE', 'NETWORK', 'SECURITY', 'DEPLOYMENT', 'STORAGE', 'UNCLASSIFIED'] as const;

export type Category = (typeof CATEGORIES)[number];

/** An incident as returned by the backend. */
export interface Incident {
  id: number;
  title: string;
  description: string;
  category: string;
  confidence: number;
  modelVersion: string;
  createdAt: string;
}

/** Body of POST /api/incidents. */
export interface IncidentRequest {
  title: string;
  description: string;
}

/** Body of GET /api/model. */
export interface ModelInfo {
  modelVersion: string;
  trainedAt: string;
  accuracy: number;
  trainSize: number;
  testSize: number;
}

/** RFC 9457 problem details returned by the backend on errors. */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
}

/** An incident prepared for display: every value is ready to render. */
export interface IncidentView {
  id: number;
  title: string;
  description: string;
  categoryLabel: string;
  categoryModifier: string;
  confidenceText: string;
  modelVersion: string;
  createdAtIso: string;
  createdAtText: string;
}

/** The model badge prepared for display. */
export interface ModelBadgeView {
  available: boolean;
  text: string;
}

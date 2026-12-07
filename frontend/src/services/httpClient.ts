import axios, { type AxiosInstance } from 'axios';
import type { ProblemDetail } from '../models/incident';

/** The small HTTP surface the services use; keeps axios inside this file. */
export interface HttpClient {
  get<T>(url: string): Promise<T>;
  post<T>(url: string, body: unknown): Promise<T>;
  delete(url: string): Promise<void>;
}

/** Creates an HTTP client bound to the given base URL (e.g. "/api"). */
export function createHttpClient(baseURL: string): HttpClient {
  const instance: AxiosInstance = axios.create({
    baseURL,
    headers: { Accept: 'application/json, application/problem+json' },
  });
  return {
    get: async <T>(url: string) => (await instance.get<T>(url)).data,
    post: async <T>(url: string, body: unknown) => (await instance.post<T>(url, body)).data,
    delete: async (url: string) => {
      await instance.delete(url);
    },
  };
}

function isProblemDetail(value: unknown): value is ProblemDetail {
  return typeof value === 'object' && value !== null;
}

/** Returns the problem "detail" of a failed request, or the fallback message. */
export function errorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError(error)) {
    const data: unknown = error.response?.data;
    if (isProblemDetail(data) && typeof data.detail === 'string' && data.detail.trim() !== '') {
      return data.detail;
    }
  }
  return fallback;
}

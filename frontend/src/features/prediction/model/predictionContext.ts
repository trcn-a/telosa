import { createContext, useContext } from 'react';
import type { Prediction } from './types';
export const PredictionContext = createContext<Record<string, Prediction>>({});
export const usePrediction = (taskId: string | undefined) => useContext(PredictionContext)[taskId ?? ''];

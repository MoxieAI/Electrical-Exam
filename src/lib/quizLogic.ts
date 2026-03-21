import { Question } from '../types';

/**
 * True Fisher-Yates modern shuffle algorithm
 */
export function shuffleArray<T>(array: T[]): T[] {
  const shuffled = [...array];
  for (let i = shuffled.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
  }
  return shuffled;
}

/**
 * Draws exactly numQuestions from the bank and randomizes their options
 */
export function prepareQuiz(bank: Question[], numQuestions: number = 20): Question[] {
  // 1. Shuffle the master bank
  const shuffledBank = shuffleArray(bank);
  
  // 2. Slice the required number of questions
  const selectedQuestions = shuffledBank.slice(0, numQuestions);
  
  // 3. Shuffle options for each selected question
  return selectedQuestions.map(q => ({
    ...q,
    options: shuffleArray(q.options)
  }));
}

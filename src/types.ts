export interface Question {
  id: string;
  text: string;
  necReference: string;
  options: string[]; // Options array (the actual text)
  correctAnswer: string; // The exact string of the correct answer
  rationale: string;
}

export interface QuizAttempt {
  studentName: string;
  score: number;
  attemptNumber: number;
  timestamp: string;
  questionIds: string[];
}

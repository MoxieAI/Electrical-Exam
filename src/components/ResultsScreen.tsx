import { motion } from "framer-motion";
import { Question } from "../types";
import { CheckCircle, XCircle } from "lucide-react";

interface AnswerRecord {
  question: Question;
  selectedAnswer: string;
  isCorrect: boolean;
}

interface ResultsScreenProps {
  score: number;
  total: number;
  answers: AnswerRecord[];
  studentName: string;
  onRestart: () => void;
}

export default function ResultsScreen({ score, total, answers, studentName, onRestart }: ResultsScreenProps) {
  const percentage = Math.round((score / total) * 100);
  const passed = percentage >= 75; // Standard passing score assumption

  return (
    <motion.div 
      initial={{ opacity: 0, scale: 0.95 }}
      animate={{ opacity: 1, scale: 1 }}
      className="flex flex-col w-full max-w-3xl mx-auto py-12 px-4 sm:px-6"
    >
      {/* Header Results Card */}
      <div className="backdrop-blur-xl bg-black/60 border border-white/10 rounded-3xl p-8 sm:p-12 text-center mb-10 shadow-2xl relative overflow-hidden">
        {/* Glow */}
        <div className={`absolute top-0 left-1/2 -translate-x-1/2 w-full h-full opacity-20 pointer-events-none blur-3xl ${passed ? 'bg-green-500/30' : 'bg-red-500/30'}`} />
        
        <h1 className="text-3xl font-extrabold text-white mb-2 uppercase tracking-wide">
          Exam Complete
        </h1>
        <p className="text-gray-400 text-lg mb-8 font-medium">
          Candidate: <span className="text-white">{studentName}</span>
        </p>

        <div className="flex items-center justify-center gap-6 mb-8">
          <div className="flex flex-col items-center">
            <span className={`text-6xl sm:text-7xl font-bold tracking-tighter ${passed ? 'text-green-500' : 'text-yellow-500'}`}>
              {percentage}%
            </span>
            <span className="text-gray-500 font-bold uppercase tracking-widest mt-2">{score} of {total} Correct</span>
          </div>
        </div>

        <button
          onClick={onRestart}
          className="bg-white/10 hover:bg-white/20 border border-white/20 text-white px-8 py-3 rounded-xl font-bold uppercase tracking-wider transition-all"
        >
          Return Home
        </button>
      </div>

      {/* Detailed Review */}
      <div className="space-y-6">
        <h2 className="text-2xl font-bold text-white mb-6 uppercase tracking-wider">Attempt Review</h2>
        {answers.map((ans, idx) => (
          <div 
            key={idx} 
            className={`backdrop-blur-md rounded-2xl p-6 border ${
              ans.isCorrect ? "bg-green-950/20 border-green-500/20" : "bg-red-950/20 border-red-500/20"
            }`}
          >
            <div className="flex gap-4">
              <div className="flex-shrink-0 mt-1">
                {ans.isCorrect ? (
                  <CheckCircle className="text-green-500" size={24} />
                ) : (
                  <XCircle className="text-red-500" size={24} />
                )}
              </div>
              <div className="space-y-3 flex-grow">
                <div className="flex justify-between items-start gap-4">
                  <h3 className="text-white font-medium text-lg leading-snug">
                    <span className="text-gray-500 mr-2">{idx + 1}.</span>
                    {ans.question.text}
                  </h3>
                  <span className="shrink-0 text-xs font-bold px-2 py-1 rounded bg-black/50 text-gray-400 border border-white/10">
                    {ans.question.necReference}
                  </span>
                </div>
                
                <div className="grid sm:grid-cols-2 gap-4 mt-4">
                  <div className="bg-black/40 rounded-xl p-4 border border-white/5">
                    <p className="text-xs text-gray-500 uppercase tracking-wider mb-1 font-bold">Your Answer</p>
                    <p className={ans.isCorrect ? "text-green-400 font-medium" : "text-red-400 font-medium line-through opacity-80"}>
                      {ans.selectedAnswer}
                    </p>
                  </div>
                  {!ans.isCorrect && (
                    <div className="bg-black/40 rounded-xl p-4 border border-green-500/10">
                      <p className="text-xs text-gray-500 uppercase tracking-wider mb-1 font-bold">Correct Answer</p>
                      <p className="text-green-400 font-medium">
                        {ans.question.correctAnswer}
                      </p>
                    </div>
                  )}
                </div>

                <div className="bg-blue-950/20 border border-blue-500/20 rounded-xl p-4 mt-2">
                  <p className="text-xs text-blue-400 uppercase tracking-wider mb-1 font-bold">Rationale</p>
                  <p className="text-blue-100/80 text-sm leading-relaxed">
                    {ans.question.rationale}
                  </p>
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>
    </motion.div>
  );
}

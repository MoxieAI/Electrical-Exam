import { motion, AnimatePresence } from "framer-motion";
import { Question } from "../types";
import { CheckCircle, Info } from "lucide-react";

interface QuizInterfaceProps {
  question: Question;
  currentIndex: number;
  totalQuestions: number;
  onAnswerSelected: (answer: string) => void;
}

export default function QuizInterface({ 
  question, 
  currentIndex, 
  totalQuestions, 
  onAnswerSelected 
}: QuizInterfaceProps) {
  return (
    <motion.div 
      key={question.id}
      initial={{ opacity: 0, x: 20 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: -20 }}
      transition={{ duration: 0.4, ease: "circOut" }}
      className="flex flex-col w-full max-w-xl mx-auto min-h-[85vh] py-8 px-4 sm:px-6"
    >
      {/* Header / Progress */}
      <div className="flex justify-between items-center mb-8">
        <div className="text-yellow-500 font-bold tracking-widest text-sm uppercase">
          Question {currentIndex + 1} <span className="text-gray-600 mx-2">/</span> <span className="text-gray-400">{totalQuestions}</span>
        </div>
        <div className="flex items-center gap-2 bg-black/40 border border-yellow-500/20 px-3 py-1.5 rounded-full backdrop-blur-md">
          <Info size={14} className="text-yellow-500" />
          <span className="text-xs font-bold text-yellow-500 tracking-wider">
            {question.necReference}
          </span>
        </div>
      </div>

      {/* Question Card */}
      <div className="backdrop-blur-xl bg-black/40 border border-white/5 rounded-3xl p-6 sm:p-8 shadow-2xl relative mb-8 flex-grow flex flex-col justify-center">
        <h2 className="text-xl sm:text-2xl font-medium text-white leading-relaxed">
          {question.text}
        </h2>
      </div>

      {/* Options Grid */}
      <div className="space-y-4">
        <AnimatePresence>
          {question.options.map((option, idx) => {
            const letters = ["A", "B", "C", "D"];
            return (
              <motion.button
                key={`${question.id}-${idx}`}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: idx * 0.1 }}
                onClick={() => onAnswerSelected(option)}
                className="w-full group backdrop-blur-md bg-white/5 border border-white/10 hover:border-yellow-500/50 hover:bg-white/10 rounded-2xl p-4 flex items-center gap-4 transition-all duration-300 text-left"
              >
                <div className="flex-shrink-0 w-10 h-10 rounded-full bg-black/50 border border-white/20 group-hover:border-yellow-500/50 flex items-center justify-center text-gray-400 group-hover:text-yellow-500 font-bold transition-colors">
                  {letters[idx]}
                </div>
                <span className="text-gray-200 font-medium text-base sm:text-lg flex-grow">
                  {option}
                </span>
                <CheckCircle 
                  className="text-yellow-500 opacity-0 group-hover:opacity-100 transition-opacity transform scale-75 group-hover:scale-100" 
                  size={24} 
                />
              </motion.button>
            );
          })}
        </AnimatePresence>
      </div>
    </motion.div>
  );
}

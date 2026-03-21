"use client";

import { useState, useEffect } from "react";
import { AnimatePresence } from "framer-motion";

import AnimatedBackground from "../components/AnimatedBackground";
import LandingScreen from "../components/LandingScreen";
import QuizInterface from "../components/QuizInterface";
import ResultsScreen from "../components/ResultsScreen";

import { Question, QuizAttempt } from "../types";
import { prepareQuiz } from "../lib/quizLogic";
import { saveAttempt } from "../lib/firebase";

// Load the placeholder JSON (user will provide the real one later)
import rawQuestions from "../data/questions.json";
const masterBank = rawQuestions as Question[];

interface AnswerRecord {
  question: Question;
  selectedAnswer: string;
  isCorrect: boolean;
}

export default function ExamApp() {
  const [studentName, setStudentName] = useState("");
  const [quizActive, setQuizActive] = useState(false);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [answers, setAnswers] = useState<AnswerRecord[]>([]);

  // Start the exam
  const handleStart = () => {
    if (!studentName.trim()) return;
    
    // Draw 20 random questions from the master bank (or fallback to max available if bank < 20)
    const numToDraw = Math.min(20, masterBank.length);
    const drawnQuestions = prepareQuiz(masterBank, numToDraw);
    
    setQuestions(drawnQuestions);
    setAnswers([]);
    setCurrentIndex(0);
    setQuizActive(true);
  };

  // Handle answering a question
  const handleAnswerSelected = async (selectedAnswer: string) => {
    const currentQ = questions[currentIndex];
    const isCorrect = selectedAnswer === currentQ.correctAnswer;
    
    const newAnswers = [
      ...answers,
      {
        question: currentQ,
        selectedAnswer,
        isCorrect
      }
    ];
    
    setAnswers(newAnswers);

    // If it's the last question, auto-grade and save
    if (currentIndex + 1 >= questions.length) {
      setQuizActive(false);
      
      const score = newAnswers.reduce((acc, curr) => acc + (curr.isCorrect ? 1 : 0), 0);
      const questionIds = questions.map(q => q.id);
      
      // Save to Firebase
      await saveAttempt(studentName, score, questionIds);
    } else {
      setCurrentIndex(currentIndex + 1);
    }
  };

  // Restart the exam
  const handleRestart = () => {
    setQuizActive(false);
    setAnswers([]);
    setQuestions([]);
    // Optionally clear student name so they can enter a new one:
    // setStudentName(""); 
  };

  // Calculate final score
  const finalScore = answers.reduce((acc, curr) => acc + (curr.isCorrect ? 1 : 0), 0);

  return (
    <main className="min-h-screen bg-transparent text-white font-sans selection:bg-yellow-500/30">
      <AnimatedBackground />
      
      <div className="container mx-auto px-4 py-8 relative z-10 flex flex-col justify-center min-h-screen">
        <AnimatePresence mode="wait">
          {!quizActive && answers.length === 0 && (
            <LandingScreen 
              key="landing"
              studentName={studentName} 
              setStudentName={setStudentName} 
              onStart={handleStart} 
            />
          )}

          {quizActive && questions.length > 0 && (
            <QuizInterface 
              key={`question-${currentIndex}`}
              question={questions[currentIndex]}
              currentIndex={currentIndex}
              totalQuestions={questions.length}
              onAnswerSelected={handleAnswerSelected}
            />
          )}

          {!quizActive && answers.length > 0 && (
            <ResultsScreen 
              key="results"
              score={finalScore}
              total={questions.length}
              answers={answers}
              studentName={studentName}
              onRestart={handleRestart}
            />
          )}
        </AnimatePresence>
      </div>
    </main>
  );
}

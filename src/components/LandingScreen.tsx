import { motion } from "framer-motion";

interface LandingScreenProps {
  studentName: string;
  setStudentName: (name: string) => void;
  onStart: () => void;
}

export default function LandingScreen({ studentName, setStudentName, onStart }: LandingScreenProps) {
  const isFormValid = studentName.trim().length >= 3; // First and last name ideally

  return (
    <motion.div 
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: -20 }}
      transition={{ duration: 0.6, ease: "easeOut" }}
      className="flex flex-col items-center justify-center min-h-[80vh] px-6 w-full max-w-md mx-auto"
    >
      <div className="w-full backdrop-blur-xl bg-black/40 border border-white/10 rounded-2xl p-8 shadow-2xl relative overflow-hidden">
        {/* Subtle glow effect behind card */}
        <div className="absolute top-[-50%] left-[-50%] w-[200%] h-[200%] bg-[radial-gradient(circle_at_center,rgba(255,215,0,0.05)_0%,transparent_50%)] z-[-1]" />
        
        <h1 className="text-4xl md:text-6xl font-black text-transparent bg-clip-text bg-gradient-to-br from-green-400 via-green-500 to-emerald-700 text-center tracking-tighter mb-2 animate-pulse drop-shadow-[0_0_15px_rgba(34,197,94,0.8)] font-mono">
          26401
          <span className="block text-2xl md:text-3xl text-green-500/80 drop-shadow-[0_0_10px_rgba(34,197,94,0.5)]">
            INTERACTIVE
          </span>
        </h1>
        <p className="text-green-800 text-sm md:text-base text-center mb-10 font-mono uppercase tracking-[0.2em] animate-pulse">
          // System Access Required
        </p>

        <div className="space-y-6">
          <div>
            <label htmlFor="studentName" className="block text-sm font-medium text-gray-300 mb-2 uppercase tracking-wide">
              Candidate Name
            </label>
            <input
              id="studentName"
              type="text"
              value={studentName}
              onChange={(e) => setStudentName(e.target.value)}
              placeholder="First and Last Name"
              className="w-full bg-black/50 border border-gray-700/50 rounded-xl px-4 py-4 text-white placeholder-gray-500 focus:outline-none focus:ring-2 focus:ring-yellow-500/50 focus:border-yellow-500/50 transition-all duration-300"
              autoComplete="off"
            />
          </div>

          <button
            onClick={onStart}
            disabled={!isFormValid}
            className={`w-full py-4 rounded-xl font-bold text-lg tracking-wide uppercase transition-all duration-300 transform ${
              isFormValid 
                ? "bg-gradient-to-r from-yellow-600 to-yellow-500 text-black hover:scale-[1.02] hover:shadow-[0_0_20px_rgba(255,215,0,0.3)] active:scale-95" 
                : "bg-gray-800 text-gray-500 cursor-not-allowed"
            }`}
          >
            Start Exam
          </button>
        </div>
      </div>
    </motion.div>
  );
}

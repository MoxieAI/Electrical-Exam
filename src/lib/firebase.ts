import { initializeApp, getApps, getApp } from 'firebase/app';
import { getFirestore, collection, doc, setDoc, getDoc } from 'firebase/firestore';

// Replace with your Firebase configuration you will provide
const firebaseConfig = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY || "PLACEHOLDER_API_KEY",
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN || "PLACEHOLDER_AUTH_DOMAIN",
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "PLACEHOLDER_PROJECT_ID",
  storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET || "PLACEHOLDER_STORAGE_BUCKET",
  messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID || "PLACEHOLDER_MESSAGING_SENDER_ID",
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID || "PLACEHOLDER_APP_ID"
};

// Initialize Firebase only if it hasn't been initialized already (critical for Next.js)
const app = !getApps().length ? initializeApp(firebaseConfig) : getApp();
const db = getFirestore(app);

/**
 * Save user attempt to Firestore.
 * If user exists, increment attempt. 
 * Assumes the name might have spaces, creates a safe ID.
 */
export async function saveAttempt(
  studentName: string, 
  score: number, 
  questionIds: string[]
) {
  try {
    const safeName = studentName.trim().toLowerCase().replace(/\s+/g, '_');
    const userRef = doc(db, "students", safeName);
    const userSnap = await getDoc(userRef);

    let attemptNumber = 1;
    if (userSnap.exists()) {
      attemptNumber = (userSnap.data().attempts || 0) + 1;
    }

    const timestamp = new Date().toISOString();

    // The assignment requires Attempt Number, Timestamp, Score, Question IDs
    await setDoc(userRef, {
      name: studentName,
      attempts: attemptNumber,
      lastScore: score,
      lastAttemptDate: timestamp
    }, { merge: true });

    // Save the specific attempt in a subcollection
    const attemptRef = doc(collection(userRef, "examLogs"));
    await setDoc(attemptRef, {
      score,
      timestamp,
      questionIds
    });

    return attemptNumber;
  } catch (error) {
    console.error("Error saving attempt to Firebase:", error);
    // Silent fail so we don't break the user experience if Firebase is not yet set up
    return -1; 
  }
}

export { db };

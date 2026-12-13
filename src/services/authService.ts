import { auth, db } from '../config/firebase';
import {
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  signOut,
  updateProfile
} from 'firebase/auth';
import { doc, getDoc, setDoc } from 'firebase/firestore';
import { User } from '../types';

const createAuthError = (message: string, cause: unknown): Error => {
  const err = new Error(message) as Error & { cause?: unknown };
  err.cause = cause;
  return err;
};

export const authService = {
  login: async (credentials: { email: string; password: string }): Promise<{ user: User; token: string }> => {
    try {
      const userCredential = await signInWithEmailAndPassword(auth, credentials.email, credentials.password);
      const token = await userCredential.user.getIdToken();

      const userDoc = await getDoc(doc(db, 'users', userCredential.user.uid));
      if (!userDoc.exists()) {
        throw new Error('User profile not found');
      }

      return {
        user: userDoc.data() as User,
        token
      };
    } catch (error: unknown) {
      const fbError = error as { code?: string; message?: string };
      if (fbError.code === 'auth/wrong-password') {
        throw createAuthError('Incorrect password. Please try again.', error);
      } else if (fbError.code === 'auth/user-not-found') {
        throw createAuthError('Invalid Credentials.', error);
      } else if (fbError.code === 'auth/invalid-credential') {
        throw createAuthError('Invalid credentials. Please check your email and password.', error);
      } else if (fbError.code === 'auth/too-many-requests') {
        throw createAuthError('Account locked due to too many failed attempts. Try again later.', error);
      }
      throw createAuthError(fbError.message || 'Login failed. Please try again.', error);
    }
  },

  register: async (data: { email: string; password: string; name: string; ward?: string }): Promise<{ user: User; token: string }> => {
    try {
      const userCredential = await createUserWithEmailAndPassword(auth, data.email, data.password);
      await updateProfile(userCredential.user, { displayName: data.name });

      const token = await userCredential.user.getIdToken();
      const joinedDate = new Date().toISOString();
      const avatar = `https://ui-avatars.com/api/?name=${encodeURIComponent(data.name)}&background=3B82F6&color=fff`;

      const newUser: User = {
        id: userCredential.user.uid,
        name: data.name,
        email: data.email,
        role: 'citizen',
        avatar,
        ward: data.ward || 'Unknown',
        joinedDate
      };

      await setDoc(doc(db, 'users', userCredential.user.uid), newUser);

      return {
        user: newUser,
        token
      };
    } catch (error: unknown) {
      const fbError = error as { code?: string; message?: string };
      if (fbError.code === 'auth/email-already-in-use') {
        throw createAuthError('Email is already in use', error);
      }
      throw createAuthError(fbError.message || 'Registration failed', error);
    }
  },

  logout: async (): Promise<void> => {
    await signOut(auth);
  },

  getProfile: async (): Promise<User> => {
    const currentUser = auth.currentUser;
    if (!currentUser) throw new Error('Not authenticated');

    const userDoc = await getDoc(doc(db, 'users', currentUser.uid));
    if (!userDoc.exists()) throw new Error('User profile not found');

    return userDoc.data() as User;
  }
};

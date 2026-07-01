import 'package:firebase_auth/firebase_auth.dart' as fb;

abstract class AuthRepository {
  /// Stream to track User's auth state changes
  Stream<fb.User?> get authStateChanges;

  /// Trigger Firebase Phone Auth flow
  Future<void> verifyPhoneNumber({
    required String phoneNumber,
    required Function(String verificationId, int? resendToken) onCodeSent,
    required Function(fb.FirebaseAuthException error) onVerificationFailed,
    required Function(fb.PhoneAuthCredential credential) onVerificationCompleted,
    required Function(String verificationId) onCodeAutoRetrievalTimeout,
    int? forceResendingToken,
  });

  /// Submit the verification OTP and sign in
  Future<fb.UserCredential> signInWithOtp({
    required String verificationId,
    required String smsCode,
  });

  /// Sign out current session
  Future<void> signOut();

  /// Get current signed in user
  fb.User? get currentUser;
}

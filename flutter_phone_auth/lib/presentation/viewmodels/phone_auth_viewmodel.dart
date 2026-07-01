import 'dart:async';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:firebase_auth/firebase_auth.dart' as fb;
import '../../data/repositories/auth_repository_impl.dart';
import '../../domain/repositories/auth_repository.dart';
import '../../domain/usecases/validate_jordan_phone.dart';

// --- State Definition ---
enum PhoneAuthStatus { idle, validating, loading, codeSent, verifying, verified, error }

class PhoneAuthState {
  final PhoneAuthStatus status;
  final String? phoneNumber;
  final String? verificationId;
  final int? resendToken;
  final int cooldownSeconds;
  final String? errorMessage;
  final bool isResendAvailable;

  PhoneAuthState({
    this.status = PhoneAuthStatus.idle,
    this.phoneNumber,
    this.verificationId,
    this.resendToken,
    this.cooldownSeconds = 0,
    this.errorMessage,
    this.isResendAvailable = false,
  });

  PhoneAuthState copyWith({
    PhoneAuthStatus? status,
    String? phoneNumber,
    String? verificationId,
    int? resendToken,
    int? cooldownSeconds,
    String? errorMessage,
    bool? isResendAvailable,
  }) {
    return PhoneAuthState(
      status: status ?? this.status,
      phoneNumber: phoneNumber ?? this.phoneNumber,
      verificationId: verificationId ?? this.verificationId,
      resendToken: resendToken ?? this.resendToken,
      cooldownSeconds: cooldownSeconds ?? this.cooldownSeconds,
      errorMessage: errorMessage ?? this.errorMessage,
      isResendAvailable: isResendAvailable ?? this.isResendAvailable,
    );
  }
}

// --- Riverpod Providers ---

/// Provider for AuthRepository
final authRepositoryProvider = Provider<AuthRepository>((ref) {
  return AuthRepositoryImpl();
});

/// Provider for Jordan Phone validation use case
final validateJordanPhoneProvider = Provider<ValidateJordanPhone>((ref) {
  return ValidateJordanPhone();
});

/// StateNotifierProvider for Jordan Phone Authentication state management
final phoneAuthProvider = StateNotifierProvider<PhoneAuthViewModel, PhoneAuthState>((ref) {
  final authRepository = ref.watch(authRepositoryProvider);
  final validateJordanPhone = ref.watch(validateJordanPhoneProvider);
  return PhoneAuthViewModel(
    authRepository: authRepository,
    validateJordanPhone: validateJordanPhone,
  );
});

// --- StateNotifier (ViewModel) Implementation ---
class PhoneAuthViewModel extends StateNotifier<PhoneAuthState> {
  final AuthRepository _authRepository;
  final ValidateJordanPhone _validateJordanPhone;
  Timer? _cooldownTimer;
  static const int _defaultCooldown = 60; // 60 seconds resend timer

  PhoneAuthViewModel({
    required AuthRepository authRepository,
    required ValidateJordanPhone validateJordanPhone,
  })  : _authRepository = authRepository,
        _validateJordanPhone = validateJordanPhone,
        super(PhoneAuthState());

  /// Triggers validation and initial OTP request
  Future<void> sendOtp(String rawPhoneNumber) async {
    state = state.copyWith(status: PhoneAuthStatus.validating, errorMessage: null);

    // 1. Validate Jordan Phone Number
    final validationResult = _validateJordanPhone(rawPhoneNumber);
    if (!validationResult.isValid) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: validationResult.errorMessage ?? 'Invalid phone number format',
      );
      return;
    }

    final normalizedNumber = validationResult.normalizedNumber!;
    state = state.copyWith(status: PhoneAuthStatus.loading, phoneNumber: normalizedNumber);

    // 2. Request OTP via Repository
    try {
      await _authRepository.verifyPhoneNumber(
        phoneNumber: normalizedNumber,
        onCodeSent: (verificationId, resendToken) {
          state = state.copyWith(
            status: PhoneAuthStatus.codeSent,
            verificationId: verificationId,
            resendToken: resendToken,
            errorMessage: null,
          );
          _startCooldownTimer();
        },
        onVerificationFailed: (exception) {
          state = state.copyWith(
            status: PhoneAuthStatus.error,
            errorMessage: _mapFirebaseError(exception),
          );
        },
        onVerificationCompleted: (credential) async {
          // Automatic SMS code resolution (works on some Android devices)
          state = state.copyWith(status: PhoneAuthStatus.verifying);
          try {
            await fb.FirebaseAuth.instance.signInWithCredential(credential);
            state = state.copyWith(status: PhoneAuthStatus.verified);
          } catch (e) {
            state = state.copyWith(
              status: PhoneAuthStatus.error,
              errorMessage: 'Auto-verification failed: ${e.toString()}',
            );
          }
        },
        onCodeAutoRetrievalTimeout: (verificationId) {
          state = state.copyWith(verificationId: verificationId);
        },
      );
    } catch (e) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: 'An unexpected error occurred: ${e.toString()}',
      );
    }
  }

  /// Triggers OTP resend if cooldown allows it
  Future<void> resendOtp() async {
    if (!state.isResendAvailable || state.phoneNumber == null) return;

    state = state.copyWith(
      status: PhoneAuthStatus.loading,
      errorMessage: null,
      isResendAvailable: false,
    );

    try {
      await _authRepository.verifyPhoneNumber(
        phoneNumber: state.phoneNumber!,
        forceResendingToken: state.resendToken,
        onCodeSent: (verificationId, resendToken) {
          state = state.copyWith(
            status: PhoneAuthStatus.codeSent,
            verificationId: verificationId,
            resendToken: resendToken,
            errorMessage: null,
          );
          _startCooldownTimer();
        },
        onVerificationFailed: (exception) {
          state = state.copyWith(
            status: PhoneAuthStatus.error,
            errorMessage: _mapFirebaseError(exception),
            isResendAvailable: true, // Allow retrying if failed
          );
        },
        onVerificationCompleted: (credential) async {
          state = state.copyWith(status: PhoneAuthStatus.verifying);
          try {
            await fb.FirebaseAuth.instance.signInWithCredential(credential);
            state = state.copyWith(status: PhoneAuthStatus.verified);
          } catch (e) {
            state = state.copyWith(
              status: PhoneAuthStatus.error,
              errorMessage: 'Auto-verification failed: ${e.toString()}',
            );
          }
        },
        onCodeAutoRetrievalTimeout: (verificationId) {
          state = state.copyWith(verificationId: verificationId);
        },
      );
    } catch (e) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: 'Resend failed: ${e.toString()}',
        isResendAvailable: true,
      );
    }
  }

  /// Verifies user input SMS pin code against sent verification ID
  Future<void> verifyOtp(String smsCode) async {
    if (state.verificationId == null) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: 'No verification session active. Please send OTP first.',
      );
      return;
    }

    if (smsCode.length < 6) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: 'Please enter a complete 6-digit OTP code',
      );
      return;
    }

    state = state.copyWith(status: PhoneAuthStatus.verifying, errorMessage: null);

    try {
      await _authRepository.signInWithOtp(
        verificationId: state.verificationId!,
        smsCode: smsCode,
      );
      state = state.copyWith(status: PhoneAuthStatus.verified);
      _cooldownTimer?.cancel();
    } on fb.FirebaseAuthException catch (e) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: _mapFirebaseError(e),
      );
    } catch (e) {
      state = state.copyWith(
        status: PhoneAuthStatus.error,
        errorMessage: 'Failed to verify OTP: ${e.toString()}',
      );
    }
  }

  /// Resets the auth flow to retry with another phone number
  void reset() {
    _cooldownTimer?.cancel();
    state = PhoneAuthState();
  }

  /// Starts the 60 seconds tick counter for OTP cooldown
  void _startCooldownTimer() {
    _cooldownTimer?.cancel();
    state = state.copyWith(cooldownSeconds: _defaultCooldown, isResendAvailable: false);

    _cooldownTimer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (state.cooldownSeconds <= 1) {
        timer.cancel();
        state = state.copyWith(cooldownSeconds: 0, isResendAvailable: true);
      } else {
        state = state.copyWith(cooldownSeconds: state.cooldownSeconds - 1);
      }
    });
  }

  /// Maps Firebase errors to friendly messages (Zain, Orange, Umniah networks)
  String _mapFirebaseError(fb.FirebaseAuthException exception) {
    switch (exception.code) {
      case 'invalid-phone-number':
        return 'The provided phone number is invalid for Jordan network configuration.';
      case 'quota-exceeded':
        return 'SMS quota exceeded for today. Please try again tomorrow.';
      case 'too-many-requests':
        return 'Too many attempts from this device. Please wait a few minutes and try again.';
      case 'session-expired':
        return 'The verification code has expired. Please request a new OTP.';
      case 'invalid-verification-code':
        return 'Incorrect OTP code entered. Please check the SMS and try again.';
      default:
        return exception.message ?? 'An error occurred during authentication. Please retry.';
    }
  }

  @override
  void dispose() {
    _cooldownTimer?.cancel();
    super.dispose();
  }
}

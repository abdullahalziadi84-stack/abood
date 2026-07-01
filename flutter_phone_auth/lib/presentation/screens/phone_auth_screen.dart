import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:pin_code_fields/pin_code_fields.dart';
import '../viewmodels/phone_auth_viewmodel.dart';

class PhoneAuthScreen extends ConsumerStatefulWidget {
  const PhoneAuthScreen({super.key});

  @override
  ConsumerState<PhoneAuthScreen> createState() => _PhoneAuthScreenState();
}

class _PhoneAuthScreenState extends ConsumerState<PhoneAuthScreen> {
  final TextEditingController _phoneController = TextEditingController();
  final TextEditingController _otpController = TextEditingController();
  final _formKey = GlobalKey<FormState>();

  @override
  void dispose() {
    _phoneController.dispose();
    _otpController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(phoneAuthProvider);
    final notifier = ref.read(phoneAuthProvider.notifier);

    // Watch status to show snackbars on errors or success
    ref.listen<PhoneAuthState>(phoneAuthProvider, (previous, next) {
      if (next.status == PhoneAuthStatus.error && next.errorMessage != null) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(next.errorMessage!),
            backgroundColor: Colors.redAccent,
            behavior: SnackBarBehavior.floating,
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
          ),
        );
      }
      if (next.status == PhoneAuthStatus.verified) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: const Text('🎉 Verification Successful! Welcome to NutriFit.'),
            backgroundColor: const Color(0xFF4CAF50),
            behavior: SnackBarBehavior.floating,
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
          ),
        );
      }
    });

    return Scaffold(
      backgroundColor: const Color(0xFFFCF9F6), // Matches NutriWhite theme
      appBar: AppBar(
        title: const Text(
          'Phone Verification',
          style: TextStyle(fontWeight: FontWeight.bold, color: Color(0xFF2B2B2B)),
        ),
        backgroundColor: Colors.transparent,
        elevation: 0,
        centerTitle: true,
        leading: state.status != PhoneAuthStatus.idle
            ? IconButton(
                icon: const Icon(Icons.arrow_back_ios_new, color: Color(0xFF2B2B2B), size: 20),
                onPressed: () => notifier.reset(),
              )
            : null,
      ),
      body: SafeArea(
        child: LayoutBuilder(
          builder: (context, constraints) {
            return Center(
              child: SingleChildScrollView(
                padding: const EdgeInsets.symmetric(horizontal: 24.0, vertical: 16.0),
                child: Container(
                  constraints: const BoxConstraints(maxWidth: 450),
                  child: AnimatedSwitcher(
                    duration: const Duration(milliseconds: 300),
                    child: _buildStatefulContent(state, notifier),
                  ),
                ),
              ),
            );
          },
        ),
      ),
    );
  }

  Widget _buildStatefulContent(PhoneAuthState state, PhoneAuthViewModel notifier) {
    final showOtpEntry = state.status == PhoneAuthStatus.codeSent ||
        state.status == PhoneAuthStatus.verifying ||
        state.status == PhoneAuthStatus.verified;

    if (showOtpEntry) {
      return _buildOtpEntryView(state, notifier);
    } else {
      return _buildPhoneEntryView(state, notifier);
    }
  }

  /// 1. Phone Entry Screen (Zain, Orange, Umniah layout support)
  Widget _buildPhoneEntryView(PhoneAuthState state, PhoneAuthViewModel notifier) {
    final isLoading = state.status == PhoneAuthStatus.loading ||
        state.status == PhoneAuthStatus.validating;

    return Form(
      key: _formKey,
      child: Column(
        key: const ValueKey('PhoneEntryForm'),
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Banner/Illustration Header
          Center(
            child: Container(
              height: 120,
              width: 120,
              decoration: BoxDecoration(
                color: const Color(0xFFFFECE5), // Light NutriCoral background
                shape: BoxShape.circle,
              ),
              alignment: Alignment.center,
              child: const Text(
                '🇯🇴',
                style: TextStyle(fontSize: 54),
              ),
            ),
          ),
          const SizedBox(height: 32),
          const Text(
            'Welcome to NutriFit',
            style: TextStyle(
              fontSize: 24,
              fontWeight: FontWeight.w900,
              color: Color(0xFF2B2B2B),
            ),
          ),
          const SizedBox(height: 8),
          const Text(
            'Enter your Jordanian mobile number to receive a secure 6-digit verification code.',
            style: TextStyle(
              fontSize: 14,
              color: Color(0xFF7D7D7D),
              height: 1.4,
            ),
          ),
          const SizedBox(height: 28),

          // Custom Jordanian flag and phone textfield row
          Container(
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: const Color(0xFFEFE8E1), width: 1.5),
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.02),
                  blurRadius: 10,
                  offset: const Offset(0, 4),
                )
              ],
            ),
            child: Row(
              children: [
                // Country Code static dropdown-lookalike matching Jordan prefix
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
                  decoration: const BoxDecoration(
                    border: Border(
                      right: BorderSide(color: Color(0xFFEFE8E1), width: 1.5),
                    ),
                  ),
                  child: Row(
                    children: const [
                      Text(
                        '🇯🇴',
                        style: TextStyle(fontSize: 20),
                      ),
                      SizedBox(width: 8),
                      Text(
                        '+962',
                        style: TextStyle(
                          fontSize: 16,
                          fontWeight: FontWeight.bold,
                          color: Color(0xFF2B2B2B),
                        ),
                      ),
                    ],
                  ),
                ),

                // Form Field for the remaining part (e.g. 7XXXXXXXX or 07XXXXXXXX)
                Expanded(
                  child: TextFormField(
                    controller: _phoneController,
                    keyboardType: TextInputType.phone,
                    inputFormatters: [
                      FilteringTextInputFormatter.digitsOnly,
                      LengthLimitingTextInputFormatter(10), // supports up to 10 chars (07XXXXXXXX)
                    ],
                    style: const TextStyle(
                      fontSize: 16,
                      fontWeight: FontWeight.bold,
                      letterSpacing: 1.2,
                    ),
                    decoration: const InputDecoration(
                      hintText: '7 XXXXXXXX',
                      hintStyle: TextStyle(color: Color(0xFFB5B5B5), letterSpacing: 1.0),
                      contentPadding: EdgeInsets.symmetric(horizontal: 16, vertical: 18),
                      border: InputBorder.none,
                      enabledBorder: InputBorder.none,
                      focusedBorder: InputBorder.none,
                    ),
                    validator: (val) {
                      if (val == null || val.trim().isEmpty) {
                        return 'Enter phone number';
                      }
                      return null;
                    },
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          const Text(
            'Supported Formats: 07XXXXXXXX or +9627XXXXXXXX (Zain, Orange, Umniah)',
            style: TextStyle(fontSize: 11, color: Color(0xFF9E9E9E)),
          ),
          const SizedBox(height: 32),

          // Verification Action Button
          SizedBox(
            width: double.infinity,
            height: 56,
            child: ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFFFF5E3A), // NutriCoral
                foregroundColor: Colors.white,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(16),
                ),
                elevation: 0,
              ),
              onPressed: isLoading
                  ? null
                  : () {
                      if (_formKey.currentState!.validate()) {
                        notifier.sendOtp(_phoneController.text.trim());
                      }
                    },
              child: isLoading
                  ? const SizedBox(
                      height: 24,
                      width: 24,
                      child: CircularProgressIndicator(
                        strokeWidth: 2.5,
                        valueColor: AlwaysStoppedAnimation<Color>(Colors.white),
                      ),
                    )
                  : const Text(
                      'Send Verification Code',
                      style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                    ),
            ),
          ),
        ],
      ),
    );
  }

  /// 2. OTP Code Verification Screen (Countdown timer and Custom Boxed inputs)
  Widget _buildOtpEntryView(PhoneAuthState state, PhoneAuthViewModel notifier) {
    final isVerifying = state.status == PhoneAuthStatus.verifying;
    final isVerified = state.status == PhoneAuthStatus.verified;

    return Column(
      key: const ValueKey('OtpEntryForm'),
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        // Success / Progress Circle
        Center(
          child: Container(
            height: 120,
            width: 120,
            decoration: BoxDecoration(
              color: isVerified ? const Color(0xFFE8F5E9) : const Color(0xFFFFF3E0),
              shape: BoxShape.circle,
            ),
            alignment: Alignment.center,
            child: Icon(
              isVerified ? Icons.check_circle_rounded : Icons.mark_email_unread_rounded,
              size: 54,
              color: isVerified ? const Color(0xFF4CAF50) : const Color(0xFFFF9800),
            ),
          ),
        ),
        const SizedBox(height: 32),
        Text(
          isVerified ? 'Verification Complete!' : 'Enter Verification Code',
          style: const TextStyle(
            fontSize: 24,
            fontWeight: FontWeight.w900,
            color: Color(0xFF2B2B2B),
          ),
        ),
        const SizedBox(height: 8),
        Text(
          isVerified
              ? 'Your account has been secured successfully.'
              : 'A 6-digit OTP code was sent to your phone number ${state.phoneNumber}.',
          style: const TextStyle(
            fontSize: 14,
            color: Color(0xFF7D7D7D),
            height: 1.4,
          ),
        ),
        const SizedBox(height: 28),

        if (!isVerified) ...[
          // Pin Code Input Fields (configured matching package best practices)
          PinCodeTextField(
            appContext: context,
            length: 6,
            obscureText: false,
            animationType: AnimationType.fade,
            pinTheme: PinTheme(
              shape: PinCodeFieldShape.box,
              borderRadius: BorderRadius.circular(12),
              fieldHeight: 52,
              fieldWidth: 46,
              activeFillColor: Colors.white,
              inactiveFillColor: Colors.white,
              selectedFillColor: Colors.white,
              activeColor: const Color(0xFFFF5E3A), // NutriCoral active
              selectedColor: const Color(0xFFFF5E3A),
              inactiveColor: const Color(0xFFEFE8E1),
            ),
            cursorColor: const Color(0xFFFF5E3A),
            animationDuration: const Duration(milliseconds: 300),
            enableActiveFill: true,
            controller: _otpController,
            keyboardType: TextInputType.number,
            onCompleted: (v) {
              notifier.verifyOtp(v);
            },
            onChanged: (value) {},
          ),
          const SizedBox(height: 16),

          // Cooldown and Resend SMS logic
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              if (state.cooldownSeconds > 0)
                Row(
                  children: [
                    const SizedBox(
                      width: 14,
                      height: 14,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        valueColor: AlwaysStoppedAnimation<Color>(Color(0xFF7D7D7D)),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Text(
                      'Resend in ${state.cooldownSeconds}s',
                      style: const TextStyle(
                        fontSize: 13,
                        fontWeight: FontWeight.w500,
                        color: Color(0xFF7D7D7D),
                      ),
                    ),
                  ],
                )
              else
                TextButton(
                  onPressed: () {
                    _otpController.clear();
                    notifier.resendOtp();
                  },
                  style: TextButton.styleFrom(
                    padding: EdgeInsets.zero,
                    minimumSize: Size.zero,
                    tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                  ),
                  child: const Text(
                    'Resend OTP Code',
                    style: TextStyle(
                      fontWeight: FontWeight.bold,
                      fontSize: 13,
                      color: Color(0xFFFF5E3A),
                    ),
                  ),
                ),
              TextButton(
                onPressed: () => notifier.reset(),
                style: TextButton.styleFrom(
                  padding: EdgeInsets.zero,
                  minimumSize: Size.zero,
                  tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                ),
                child: const Text(
                  'Change Phone Number',
                  style: TextStyle(
                    fontSize: 13,
                    color: Color(0xFF7D7D7D),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 32),

          // Verification Action Button
          SizedBox(
            width: double.infinity,
            height: 56,
            child: ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFF2B2B2B), // NutriCharcoal style
                foregroundColor: Colors.white,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(16),
                ),
                elevation: 0,
              ),
              onPressed: isVerifying
                  ? null
                  : () {
                      notifier.verifyOtp(_otpController.text.trim());
                    },
              child: isVerifying
                  ? const SizedBox(
                      height: 24,
                      width: 24,
                      child: CircularProgressIndicator(
                        strokeWidth: 2.5,
                        valueColor: AlwaysStoppedAnimation<Color>(Colors.white),
                      ),
                    )
                  : const Text(
                      'Verify Code',
                      style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                    ),
            ),
          ),
        ] else ...[
          // Success Navigation Action Button
          SizedBox(
            width: double.infinity,
            height: 56,
            child: ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFF4CAF50), // Green Success
                foregroundColor: Colors.white,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(16),
                ),
                elevation: 0,
              ),
              onPressed: () {
                // Return or Route back to Dashboard screen
                Navigator.of(context).pop();
              },
              child: const Text(
                'Go to Dashboard',
                style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
              ),
            ),
          ),
        ],
      ],
    );
  }
}

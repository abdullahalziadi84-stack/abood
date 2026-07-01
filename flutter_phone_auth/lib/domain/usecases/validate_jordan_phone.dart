class JordanPhoneValidationResult {
  final bool isValid;
  final String? normalizedNumber; // format: +9627XXXXXXXX
  final String? errorMessage;

  JordanPhoneValidationResult({
    required this.isValid,
    this.normalizedNumber,
    this.errorMessage,
  });
}

class ValidateJordanPhone {
  /// Regular expression to match Jordan mobile numbers:
  /// - Starting with 077, 078, 079 followed by 7 digits.
  /// - Starting with +96277, +96278, +96279 followed by 7 digits.
  /// - Starting with 96277, 96278, 96279 followed by 7 digits.
  static final RegExp _localPattern = RegExp(r'^07[789]\d{7}$');
  static final RegExp _intlPattern = RegExp(r'^\+?9627[789]\d{7}$');

  JordanPhoneValidationResult call(String input) {
    // Strip all whitespaces, dashes, and parentheses
    final cleaned = input.replaceAll(RegExp(r'[\s\-()]+'), '');

    if (cleaned.isEmpty) {
      return JordanPhoneValidationResult(
        isValid: false,
        errorMessage: 'Phone number cannot be empty',
      );
    }

    // Check if it is local Jordanian format (07XXXXXXXX)
    if (_localPattern.hasMatch(cleaned)) {
      // Convert to international format: e.g., 0791234567 -> +962791234567
      final nationalPart = cleaned.substring(1); // strip leading '0'
      final normalized = '+962$nationalPart';
      return JordanPhoneValidationResult(
        isValid: true,
        normalizedNumber: normalized,
      );
    }

    // Check if it is international format (+9627XXXXXXXX or 9627XXXXXXXX)
    if (_intlPattern.hasMatch(cleaned)) {
      final normalized = cleaned.startsWith('+') ? cleaned : '+$cleaned';
      return JordanPhoneValidationResult(
        isValid: true,
        normalizedNumber: normalized,
      );
    }

    // Identify common issues to provide smart, descriptive error feedback
    if (cleaned.startsWith('0') && cleaned.length != 10) {
      return JordanPhoneValidationResult(
        isValid: false,
        errorMessage: 'Local Jordanian number must be exactly 10 digits starting with 07',
      );
    }

    if ((cleaned.startsWith('962') || cleaned.startsWith('+962')) && 
        !(cleaned.contains(RegExp(r'9627[789]')) || cleaned.contains(RegExp(r'\+9627[789]')))) {
      return JordanPhoneValidationResult(
        isValid: false,
        errorMessage: 'Invalid Jordan carrier prefix. Must be Zain (79), Umniah (78), or Orange (77)',
      );
    }

    return JordanPhoneValidationResult(
      isValid: false,
      errorMessage: 'Invalid Jordanian phone format. Use 07XXXXXXXX or +9627XXXXXXXX',
    );
  }
}

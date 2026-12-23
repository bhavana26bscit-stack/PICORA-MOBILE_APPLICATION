import '../constants/app_constants.dart';

class InputValidator {
  InputValidator._();

  static final RegExp _controlChars = RegExp(r'[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]');

  static String sanitizeSearchQuery(String raw) {
    final cleaned = raw.replaceAll(_controlChars, '').replaceAll(RegExp(r'\s+'), ' ').trim();
    if (cleaned.length > AppConstants.maxSearchLength) {
      return cleaned.substring(0, AppConstants.maxSearchLength);
    }
    return cleaned;
  }

  static String sanitizeNote(String raw) {
    final cleaned = raw.replaceAll(_controlChars, '').trim();
    if (cleaned.length > AppConstants.maxNoteLength) {
      return cleaned.substring(0, AppConstants.maxNoteLength);
    }
    return cleaned;
  }

  static String? validateNote(String raw, {required String tooLongMessage}) {
    final cleaned = raw.replaceAll(_controlChars, '').trim();
    if (cleaned.length > AppConstants.maxNoteLength) {
      return tooLongMessage;
    }
    return null;
  }
}

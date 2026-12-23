class AppConstants {
  AppConstants._();

  static const String appName = 'PICORA';
  static const String appTagline = 'Stories behind real heritage photographs';
  static const String packageId = 'com.picora.heritage';
  static const String version = '1.0.0';

  static const String heritageAssetPath = 'assets/data/heritage_items.json';
  static const String quizAssetPath = 'assets/data/quiz_questions.json';
  static const String logoAssetPath = 'assets/icons/picora_logo.png';
  static const String creditsAssetPath = 'assets/images/heritage/wikimedia_credits.json';

  static const int maxSearchLength = 80;
  static const int maxNoteLength = 500;

  static const List<String> supportedLocales = ['en', 'ta', 'hi'];
  static const List<String> categories = [
    'all',
    'monument',
    'temple',
    'architecture',
    'living_heritage',
  ];
  static const List<String> regions = [
    'all',
    'North',
    'South',
    'East',
    'West',
    'Central',
    'Northeast',
    'Global',
  ];
}

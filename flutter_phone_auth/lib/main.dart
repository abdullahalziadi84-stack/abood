import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:google_fonts/google_fonts.dart';
import 'presentation/screens/phone_auth_screen.dart';

void main() async {
  // Ensure Flutter engine bindings are initialized prior to Firebase initialization
  WidgetsFlutterBinding.ensureInitialized();

  // Initialize Firebase App for multi-platform (Android, iOS, Web)
  // Ensure google-services.json (Android) or GoogleService-Info.plist (iOS) is added.
  try {
    await Firebase.initializeApp();
  } catch (e) {
    debugPrint('Firebase initialization failed: $e');
  }

  runApp(
    // ProviderScope is mandatory for Riverpod state tracking across the widget tree
    const ProviderScope(
      child: MyApp(),
    ),
  );
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'NutriFit Jordan',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        useMaterial3: true,
        // Premium typography configuration using Google Fonts
        textTheme: GoogleFonts.nunitoTextTheme(
          Theme.of(context).textTheme,
        ),
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFFFF5E3A), // NutriCoral
          primary: const Color(0xFFFF5E3A),
          secondary: const Color(0xFF2B2B2B), // NutriCharcoal
          background: const Color(0xFFFCF9F6), // NutriWhite
        ),
      ),
      home: const PhoneAuthScreen(),
    );
  }
}

import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:firebase_core/firebase_core.dart';
import 'firebase_options.dart';

import 'package:flutter_fe/core/route/route_constants.dart';
import 'package:flutter_fe/core/route/router.dart' as router;
import 'package:flutter_fe/core/theme/app_theme.dart';
import 'package:flutter_fe/data/services/auth_api.dart';
import 'package:flutter_fe/logic/auth/auth_bloc.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  await Firebase.initializeApp(options: DefaultFirebaseOptions.currentPlatform);

  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MultiBlocProvider(
      providers: [BlocProvider(create: (_) => AuthBloc(AuthApi()))],
      child: MaterialApp(
        debugShowCheckedModeBanner: false,
        title: 'Trendify Shop',
        theme: AppTheme.lightTheme(context),
        themeMode: ThemeMode.light,
        onGenerateRoute: router.generateRoute,
        initialRoute: onbordingScreenRoute,
      ),
    );
  }
}

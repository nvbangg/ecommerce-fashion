import 'package:flutter/material.dart';
import 'package:flutter_fe/core/constants/app_colors.dart';

import 'package:flutter_fe/core/constants/app_sizes.dart';

CheckboxThemeData checkboxThemeData = CheckboxThemeData(
  checkColor: WidgetStateProperty.all(Colors.white),
  shape: const RoundedRectangleBorder(
    borderRadius: BorderRadius.all(
      Radius.circular(defaultBorderRadius / 2),
    ),
  ),
  side: const BorderSide(color: whileColor40),
);

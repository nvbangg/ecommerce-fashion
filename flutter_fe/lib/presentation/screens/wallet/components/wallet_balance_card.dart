import 'package:flutter/material.dart';
import 'package:flutter_fe/core/constants/app_colors.dart';
import 'package:flutter_fe/core/constants/app_sizes.dart';


class WalletBalanceCard extends StatelessWidget {
  const WalletBalanceCard({
    super.key,
    required this.balance,
    required this.onTabChargeBalance,
  });

  final double balance;
  final VoidCallback onTabChargeBalance;

  @override
  Widget build(BuildContext context) {
    return AspectRatio(
      aspectRatio: 2,
      child: Column(
        children: [
          Expanded(
            child: Container(
              width: double.infinity,
              padding: const EdgeInsets.all(defaultPadding),
              decoration: const BoxDecoration(
                color: primaryColor,
                borderRadius: BorderRadius.only(
                  topLeft: Radius.circular(defaultBorderRadius),
                  topRight: Radius.circular(defaultBorderRadius),
                ),
              ),
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Text(
                    "Your current balance",
                    style: TextStyle(
                        color: whileColor80,
                        fontWeight: FontWeight.w500,
                        fontSize: 12),
                  ),
                  const SizedBox(height: defaultPadding / 2),
                  Text(
                    "\$${balance.toStringAsFixed(2)}",
                    style: Theme.of(context)
                        .textTheme
                        .headlineSmall!
                        .copyWith(color: Colors.white),
                  )
                ],
              ),
            ),
          ),
          ElevatedButton(
            onPressed: onTabChargeBalance,
            style: ElevatedButton.styleFrom(
              backgroundColor: const Color(0xFF9581FF),
              shape: const RoundedRectangleBorder(
                borderRadius: BorderRadius.only(
                  bottomLeft: Radius.circular(defaultBorderRadius),
                  bottomRight: Radius.circular(defaultBorderRadius),
                ),
              ),
            ),
            child: const Text("+ Charge Balance"),
          )
        ],
      ),
    );
  }
}

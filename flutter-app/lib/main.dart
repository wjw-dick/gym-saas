import 'package:flutter/material.dart';
import 'package:webview_flutter/webview_flutter.dart';

/// 默认指向 Android 模拟器宿主机；真机/生产通过
/// flutter run --dart-define=H5_URL=https://h5.your-domain.com/
const String h5Url = String.fromEnvironment(
  'H5_URL',
  defaultValue: 'http://10.0.2.2:5174/',
);

void main() {
  runApp(const LikeFitApp());
}

class LikeFitApp extends StatelessWidget {
  const LikeFitApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: '力刻健身',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFFFF6B35),
          primary: const Color(0xFFFF6B35),
        ),
        useMaterial3: true,
      ),
      home: const MemberWebShell(),
    );
  }
}

class MemberWebShell extends StatefulWidget {
  const MemberWebShell({super.key});

  @override
  State<MemberWebShell> createState() => _MemberWebShellState();
}

class _MemberWebShellState extends State<MemberWebShell> {
  late final WebViewController _controller;
  var _loading = true;

  @override
  void initState() {
    super.initState();
    _controller = WebViewController()
      ..setJavaScriptMode(JavaScriptMode.unrestricted)
      ..setBackgroundColor(const Color(0xFFF5F6F8))
      ..setNavigationDelegate(
        NavigationDelegate(
          onPageStarted: (_) => setState(() => _loading = true),
          onPageFinished: (_) => setState(() => _loading = false),
          onWebResourceError: (_) => setState(() => _loading = false),
        ),
      )
      ..loadRequest(Uri.parse(h5Url));
  }

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: false,
      onPopInvoked: (didPop) async {
        if (didPop) return;
        if (await _controller.canGoBack()) {
          await _controller.goBack();
        }
      },
      child: Scaffold(
        appBar: AppBar(
          title: const Text('力刻健身'),
          backgroundColor: const Color(0xFF101827),
          foregroundColor: Colors.white,
          actions: [
            IconButton(
              tooltip: '刷新',
              onPressed: () => _controller.reload(),
              icon: const Icon(Icons.refresh),
            ),
          ],
        ),
        body: Stack(
          children: [
            WebViewWidget(controller: _controller),
            if (_loading) const LinearProgressIndicator(minHeight: 2),
          ],
        ),
      ),
    );
  }
}

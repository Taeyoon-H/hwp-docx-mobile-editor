# iPhone 개발판

Java로 작성한 UIKit 화면과 Android의 문서 엔진을 함께 컴파일합니다. iOS 16 이상을 대상으로 합니다. **문서 열기**에서 파일 앱의 HWP 5·HWPX·DOCX를 선택하고 본문을 누르면 해당 구간을 편집할 수 있습니다. **적용**으로 반영한 수정은 하단에서 실행 취소·다시 실행할 수 있습니다. **복사본 저장**으로 파일 앱에 내보냅니다. 기본 앱의 파일·폴더 탐색을 사용합니다.

## 빌드

저장소 루트에서 JDK 17과 Gradle Wrapper로 Java 소스를 컴파일할 수 있습니다.

```sh
./gradlew -p ios classes
```

Apple Silicon Mac에 Xcode 26 이상과 iPhone 시뮬레이터를 설치한 뒤 아래 명령으로 시뮬레이터용 앱을 만듭니다. `ios/build/iphone` 아래의 `.app`을 부팅된 시뮬레이터에 설치합니다.

```sh
./gradlew -p ios robovmInstall -Psimulator -PiosArch=arm64-simulator
app=ios/build/iphone/MobileEditor.app
codesign --force --sign - "$app"
xcrun simctl install booted "$app"
xcrun simctl launch booted io.github.taeyoon-h.hwp-docx-mobile-editor
```

CI는 별도 `-Psmoke` 구성으로 세 형식의 자체 생성 표본을 열고 수정·실행 취소·다시 실행한 후 저장 결과를 다시 읽습니다. 일반 앱에는 시험용 진입점과 표본 생성기가 포함되지 않습니다. 실제 iPhone 설치 및 TestFlight에는 개발자 팀의 서명과 프로비저닝이 필요합니다. [iPhone 검사 기록](https://github.com/Taeyoon-H/hwp-docx-mobile-editor/actions/workflows/iphone.yml) · [Apple 제출 기준](https://developer.apple.com/support/upcoming-requirements/) · [기능별 작업 목록](../docs/ROADMAP.md)

## 라이선스

앱에서 **정보**를 누르면 자체 코드의 MIT와 런타임 고지를 열 수 있습니다. [제3자 라이선스와 소스 배포본](../THIRD_PARTY_NOTICES.md) · [iPhone 런타임 원문](../licenses/ios)

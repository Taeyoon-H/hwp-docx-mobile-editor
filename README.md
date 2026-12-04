# HWP & DOCX Mobile Editor

광고 없이 HWP 5, HWPX, DOCX의 본문을 읽고 편집하는 모바일 앱입니다. Android 8.0 이상에서 설치할 수 있으며, iPhone용 UIKit 개발판도 같은 Java 문서 엔진을 사용합니다.

[Android APK와 체크섬 다운로드](https://github.com/Taeyoon-H/hwp-docx-mobile-editor/releases/tag/v0.4.0) · [iPhone 개발판과 빌드 방법](ios/README.md) · [구현 기능과 할 일](docs/ROADMAP.md) · [긴 문서 및 구형·신형 HWP 시험 결과](docs/COMPATIBILITY.md)

<img src="docs/screenshots/home.png" alt="최근 문서가 표시되는 메인 화면" width="215"> <img src="docs/screenshots/folders.png" alt="연결한 폴더의 하위 폴더와 문서" width="215"> <img src="docs/screenshots/reader.png" alt="DOCX 본문과 하단 탐색 바" width="215">

## 사용 방법

Android의 읽기 화면에서 **도구 → 실행 취소 / 다시 실행**으로 최근 문단 수정 20회를 되짚을 수 있습니다. **도구 → 문단으로 이동**에 번호를 입력하면 긴 문서의 해당 위치로 이동합니다.

1. **메인 → 문서 열기**(오른쪽 위)에서 파일을 고릅니다. 메인에는 최근에 연 문서가 최신순으로 최대 20개 표시됩니다. 항목을 누르면 다시 열립니다.
2. 본문을 누르고 문장을 고친 뒤 **적용**을 누릅니다. **찾기**는 일치하는 본문 구간을 보여 줍니다. 하단 **문서** 탭으로 돌아오면 입력 중인 문단을 이어서 편집할 수 있습니다. 열린 문서가 없으면 시스템 파일 선택기가 열립니다.
3. **복사본 저장**에서 위치를 고릅니다. 앱은 원래 형식으로 직렬화한 본문을 대조한 뒤, 저장된 파일을 다시 읽어 바이트까지 확인합니다. 저장하기 전까지 편집 내용은 메모리에 있으며 앱 프로세스 종료 시 사라집니다.

4. **설정**에서 읽기 글자 크기를 바꾸거나 최근 문서 기록을 지울 수 있습니다. 파일 제공자의 권한이 만료되었거나 파일을 옮겼다면 **문서 열기**에서 다시 선택하세요.
5. **메인 → 폴더별 보기 → 폴더 추가**에서 기기의 폴더를 연결합니다. 연결한 폴더와 그 하위 폴더에서 HWP·HWPX·DOCX를 열 수 있습니다. **상위**로 돌아가거나 **새로고침**으로 변경된 목록을 읽습니다. 연결 목록에서 **연결 해제**를 누르면 읽기 권한과 해당 연결의 최근 기록을 지웁니다.

## 버전과 브랜치

버전 번호는 `MAJOR.MINOR.PATCH` 순서입니다. 호환성을 깨는 변경은 MAJOR, 호환되는 기능 추가는 MINOR, 호환되는 버그 수정은 PATCH를 올립니다. 현재 `0.x`는 초기 개발 단계입니다. 폴더 탐색처럼 사용자가 체감하는 기능은 `0.2.0 → 0.3.0`, 해당 버전의 수정은 `0.3.0 → 0.3.1`로 관리합니다. [Semantic Versioning 2.0.0](https://semver.org/lang/ko/)

각 버전은 `main`에서 `release/X.Y.Z`를 만들고 앱의 `versionName`을 맞춥니다. Android 배포마다 `versionCode`도 올립니다. 검증한 커밋을 `main`에 반영하고 같은 커밋에 `vX.Y.Z` 태그와 GitHub Release를 남깁니다. 공개한 버전의 후속 수정은 새 버전 브랜치에서 진행합니다. 이전 저장소에서 가져온 `release/0.1.0`과 `release/0.1.1`은 이 저장소로 이전된 당시 소스를 가리킵니다.

## 형식별 지원 범위

| 형식 | 편집할 수 있는 내용 | 보존 및 제한 |
| --- | --- | --- |
| HWP | HWP 5 바이너리의 압축·비압축 본문과 표 안의 문단 | CFB 컨테이너를 다시 구성하고 수정한 본문·글자 위치·텍스트 미리보기를 갱신합니다. 암호, 배포용, 서명 등 특수 헤더 플래그가 있는 문서는 거절합니다. |
| HWPX | UTF-8로 작성된 표준 경로의 여러 섹션과 표 안의 본문 | 수정한 섹션을 다시 쓰고 스타일·미디어 등 다른 파트를 복사합니다. |
| DOCX | 일반 WordprocessingML 본문과 표 셀, 빈 문단 | 기본 본문 경로의 XML을 편집합니다. 스타일·관계·미디어를 보존합니다. 머리말·꼬리말 전용 파트의 편집은 지원 범위 밖입니다. |

0.4.0은 **본문 편집 시험판**입니다. 표의 셀 내용은 읽기 순서대로 보여 주며 페이지 조판, 그림, 수식의 시각 편집과 문단 추가·삭제, 새 서식 지정은 제공하지 않습니다. 탭, 필드, 개체가 있는 문단은 여러 편집 구간으로 나뉠 수 있습니다. 줄바꿈을 붙여 넣으면 해당 구간 안에서 공백으로 처리합니다. HWP 3.x와 이미지로만 구성된 스캔의 문자 인식도 지원 범위 밖입니다. 복사본의 그림 미리보기와 일부 레이아웃 캐시는 원본 상태로 남을 수 있습니다. 복잡한 문서의 인쇄 레이아웃은 원래 편집기에서도 확인해 주세요.

## 소스 구성

| 경로 | 역할 |
| --- | --- |
| `app/src/main/java/io/github/haetae8554/mobileeditor/core` | 공통 편집 모델, ZIP·XML, HWP·CFB 읽기 및 쓰기, 입력 제한 |
| `app/src/main/java/io/github/haetae8554/mobileeditor/storage` | Android 파일 선택기의 URI 처리, 원본 보호, 저장 결과 대조 |
| `app/src/main/java/io/github/haetae8554/mobileeditor/ui` | 문서 열기, 읽기, 검색, 편집, 회전 시 세션 유지 |
| `app/src/test` | 문서 왕복 및 보안 회귀 테스트 |
| `tools` | Windows 릴리스 서명 |
| `licenses` | 빌드 도구 고지와 Maven 의존성 라이선스 목록 |

## 빌드 및 검증

JDK 17, Android SDK Platform 36, Build Tools 35.0.0을 설치하고 `ANDROID_HOME`을 SDK 경로로 설정합니다. Gradle Wrapper 8.13과 Android Gradle Plugin 8.12.0을 고정했습니다.

```sh
./gradlew :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease :app:bundleRelease
```

Windows에서는 `gradlew.bat`를 사용합니다. Android Studio에서 프로젝트 루트를 열 수도 있습니다. 개발자가 직접 배포할 때에는 자신의 키로 서명해야 합니다. Windows에서 JDK 17의 `JAVA_HOME`과 Build Tools 36.0.0까지 설정한 뒤 `tools/sign-release.ps1`을 실행하면 APK, AAB 및 APK 체크섬이 `dist`에 생성됩니다. 처음 실행할 때 전용 키를 생성하고 이후에는 같은 키를 사용합니다. 키 저장소와 암호의 복구 가능한 백업은 배포자가 관리해야 합니다. 기본 암호 파일은 현재 Windows 계정의 DPAPI로 보호됩니다.

## 라이선스와 개인정보

자체 코드와 UI 그래픽은 MIT 라이선스입니다. 저작권 및 허가 고지를 유지하면 상업적 이용·수정·재배포가 가능합니다. 본 제품은 한컴의 HWP 문서 파일(.hwp) 공개 문서를 참고하여 개발하였습니다.

[MIT 라이선스](LICENSE) · [제3자 라이선스](THIRD_PARTY_NOTICES.md) · [개인정보 처리 안내](PRIVACY.md) · [보안 검사와 보고](SECURITY.md)

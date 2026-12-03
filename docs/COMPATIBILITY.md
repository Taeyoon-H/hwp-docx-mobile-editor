# 문서 호환성 검사

| 표본 | 검사 방법 | 결과 |
| --- | --- | --- |
| HWP 3.00, 88,880바이트 | 파일 서명 확인 후 열기 | HWP 3.x로 식별하고 변환 안내. 현재 읽기·편집 미지원 |
| HWP 5 `english.hwp` | 본문 수정, 저장, 재열기 후 전체 47구간 비교 | 통과. 독립 hwplib 리더에서도 수정 내용 확인 |
| HWP 5 `-2024.hwp` | 같은 절차로 전체 2구간 비교 | 통과. 독립 hwplib 리더에서도 수정 내용 확인 |
| HWPX `-2024.hwpx` | 본문 수정, 저장, 재열기 후 전체 4구간 비교 | 통과 |
| 자체 생성 DOCX 6,000문단 | 1·3,001·6,000번째 수정, 저장 후 6,000문단 전체 비교 | JVM 회귀 테스트 통과 |
| 자체 생성 HWPX 3섹션 × 2,000문단 | 역순으로 저장한 섹션을 읽고 동일하게 편집·검증 | JVM 회귀 테스트 통과 |

외부 표본은 저장소와 APK에 포함하지 않습니다. 표본은 아래 고정 리비전의 원본이며, 파일명에 포함된 연도는 표본 이름입니다. 한글 제품의 세부 버전이나 페이지 배치까지 확인한 결과로 해석할 수 없습니다. [HWP 3 표본](https://github.com/edwardkim/rhwp/blob/981ce66b4183b13c1a3b5907e04a8969c8c42034/fuzz/corpus/parse_hwp3/hwp3-sample.hwp) · [HWP 5 표본](https://github.com/edwardkim/rhwp/tree/981ce66b4183b13c1a3b5907e04a8969c8c42034/fuzz/corpus/parse_hwp) · [HWPX 표본](https://github.com/edwardkim/rhwp/blob/981ce66b4183b13c1a3b5907e04a8969c8c42034/fuzz/corpus/parse_hwpx/-2024.hwpx)

저장소 루트에서 `./gradlew :app:testReleaseUnitTest`를 실행하면 테스트 중에 긴 문서를 생성하고 결과 본문을 대조합니다. HWP 5 압축·비압축과 8,000자 문단의 확장·축소도 시험합니다. 8 MiB 입력과 총 60만 자 등 앱의 문서 처리 한계는 계속 적용됩니다. [테스트 소스](../app/src/test/java/io/github/haetae8554/mobileeditor/core)

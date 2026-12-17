#!/usr/bin/env python3
"""업로드 키스토어를 구글 드라이브에서 받아 온다(release.yml 전용, 휴대폰만으로 설정할 때의 경로).

사람이 드라이브의 키스토어 파일을 Play 업로드용 서비스 계정 이메일과 '뷰어'로 공유하고,
그 파일 ID를 시크릿 UPLOAD_KEYSTORE_DRIVE_FILE_ID로 넣으면, 같은 서비스 계정 키
(PLAY_SERVICE_ACCOUNT_JSON)로 읽기 전용 다운로드만 한다. 파일 내용은 출력하지 않는다.
"""

import io
import json
import os
import sys

from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaIoBaseDownload

SCOPES = ["https://www.googleapis.com/auth/drive.readonly"]


def main():
    if len(sys.argv) != 3:
        sys.exit("사용법: drive_fetch.py <드라이브 파일 ID> <저장 경로>")
    file_id, out_path = sys.argv[1], sys.argv[2]
    raw = os.environ.get("PLAY_SERVICE_ACCOUNT_JSON", "")
    if not raw.strip():
        sys.exit("PLAY_SERVICE_ACCOUNT_JSON 시크릿이 비어 있다.")
    creds = service_account.Credentials.from_service_account_info(json.loads(raw), scopes=SCOPES)
    drive = build("drive", "v3", credentials=creds, cache_discovery=False)
    request = drive.files().get_media(fileId=file_id, supportsAllDrives=True)
    buffer = io.BytesIO()
    downloader = MediaIoBaseDownload(buffer, request)
    done = False
    while not done:
        _, done = downloader.next_chunk()
    with open(out_path, "wb") as f:
        f.write(buffer.getvalue())
    print(f"키스토어 {len(buffer.getvalue())}바이트 받음")


if __name__ == "__main__":
    main()

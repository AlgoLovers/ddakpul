#!/usr/bin/env python3
"""딱풀 Play Console 업로드·승급 스크립트(GitHub Actions release.yml 전용).

Google Play Developer API(edits)를 직접 호출한다. 서드파티 액션·Gradle 플러그인 없이
구글 공식 클라이언트만 쓴다. 서비스 계정 키는 환경변수 PLAY_SERVICE_ACCOUNT_JSON(내용 그대로)로만
받고, 파일로 쓰거나 출력하지 않는다.

  upload  : AAB를 올려 지정 트랙(기본 internal)에 출시. 릴리스 노트는
            app/src/main/play/release-notes/<locale>/default.txt 에서 읽는다.
  promote : 이미 올라간 versionCode를 다른 트랙(기본 production)으로 단계적 출시.
"""

import argparse
import json
import os
import pathlib
import sys

from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaFileUpload

PACKAGE_NAME = "com.ddakpul.math"
SCOPES = ["https://www.googleapis.com/auth/androidpublisher"]
RELEASE_NOTES_MAX_CHARS = 500


def publisher():
    raw = os.environ.get("PLAY_SERVICE_ACCOUNT_JSON", "")
    if not raw.strip():
        sys.exit("PLAY_SERVICE_ACCOUNT_JSON 시크릿이 비어 있다.")
    creds = service_account.Credentials.from_service_account_info(json.loads(raw), scopes=SCOPES)
    return build("androidpublisher", "v3", credentials=creds, cache_discovery=False)


def release_notes(notes_dir: pathlib.Path):
    notes = []
    for locale_dir in sorted(p for p in notes_dir.iterdir() if p.is_dir()):
        text = (locale_dir / "default.txt").read_text(encoding="utf-8").strip()
        if len(text) > RELEASE_NOTES_MAX_CHARS:
            sys.exit(f"{locale_dir.name} 릴리스 노트가 {len(text)}자로 {RELEASE_NOTES_MAX_CHARS}자를 넘는다.")
        notes.append({"language": locale_dir.name, "text": text})
    return notes


def track_release(version_code, status, user_fraction, notes):
    if status == "inProgress" and user_fraction >= 1:
        status = "completed"  # 100%는 단계적 출시가 아니라 전체 출시다.
    release = {"versionCodes": [str(version_code)], "status": status, "releaseNotes": notes}
    if status == "inProgress":
        release["userFraction"] = user_fraction
    return release


def commit(api, edit_id, track, release):
    edits = api.edits()
    edits.tracks().update(
        packageName=PACKAGE_NAME,
        editId=edit_id,
        track=track,
        body={"track": track, "releases": [release]},
    ).execute()
    edits.commit(packageName=PACKAGE_NAME, editId=edit_id).execute()


def upload(args):
    api = publisher()
    edit_id = api.edits().insert(packageName=PACKAGE_NAME, body={}).execute()["id"]
    media = MediaFileUpload(str(args.aab), mimetype="application/octet-stream", resumable=True)
    bundle = api.edits().bundles().upload(packageName=PACKAGE_NAME, editId=edit_id, media_body=media).execute()
    version_code = bundle["versionCode"]
    notes = release_notes(args.notes_dir)
    commit(api, edit_id, args.track, track_release(version_code, args.status, args.user_fraction, notes))
    print(f"versionCode {version_code} → {args.track} ({args.status}) 업로드 완료")


def promote(args):
    api = publisher()
    edit_id = api.edits().insert(packageName=PACKAGE_NAME, body={}).execute()["id"]
    notes = release_notes(args.notes_dir)
    commit(api, edit_id, args.track, track_release(args.version_code, args.status, args.user_fraction, notes))
    print(f"versionCode {args.version_code} → {args.track} ({args.status}, {args.user_fraction:.0%}) 출시 완료")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    for name in ("upload", "promote"):
        p = sub.add_parser(name)
        p.add_argument("--track", default="internal" if name == "upload" else "production")
        p.add_argument("--status", default="completed" if name == "upload" else "inProgress",
                       choices=["completed", "inProgress", "draft"])
        p.add_argument("--user-fraction", type=float, default=0.2)
        p.add_argument("--notes-dir", type=pathlib.Path,
                       default=pathlib.Path("app/src/main/play/release-notes"))
    sub.choices["upload"].add_argument("--aab", type=pathlib.Path, required=True)
    sub.choices["promote"].add_argument("--version-code", type=int, required=True)
    args = parser.parse_args()
    if not 0 < args.user_fraction <= 1:
        sys.exit("--user-fraction는 0보다 크고 1 이하여야 한다.")
    upload(args) if args.command == "upload" else promote(args)


if __name__ == "__main__":
    main()

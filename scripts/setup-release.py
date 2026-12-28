#!/usr/bin/env python3
"""자동 출시에 필요한 GitHub 시크릿 5개를 한 번에 넣는다. 사람이 직접 실행한다(docs/RELEASE.md 7절).

사용법: python3 scripts/setup-release.py [서비스 계정 JSON 파일]
        JSON을 적지 않으면 다운로드 폴더에서 가장 최근의 서비스 계정 파일을 찾는다.

이 컴퓨터의 keystore.properties와 업로드 키를 읽어 `gh secret set`으로만 보낸다. 값은 화면에 찍지 않는다.
보내기 전에 업로드 키가 맞는 열쇠인지 지문(SHA1)으로 확인하고, 다르면 아무것도 보내지 않는다.
"""

import base64
import json
import os
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
REPO = "AlgoLovers/ddakpul"


def read_properties(path):
    values = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and line[0] not in "#!" and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = re.sub(r"\\(.)", r"\1", value.strip())
    return values


def service_account(path):
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    return data if isinstance(data, dict) and data.get("type") == "service_account" and data.get("client_email") else None


def find_json(args):
    if args:
        paths = [pathlib.Path(args[0]).expanduser()]
    else:
        found = (pathlib.Path.home() / "Downloads").glob("*.json")
        paths = sorted(found, key=lambda p: p.stat().st_mtime, reverse=True)
    for path in paths:
        if service_account(path):
            return path
    sys.exit("서비스 계정 JSON 파일을 찾지 못했어요. 파일 위치를 뒤에 적어 다시 실행해 주세요.")


def check_key(store, props):
    workflow = (ROOT / ".github/workflows/release.yml").read_text(encoding="utf-8")
    expected = re.search(r'EXPECTED_UPLOAD_SHA1: "([0-9A-F:]+)"', workflow).group(1)
    result = subprocess.run(
        ["keytool", "-J-Duser.language=en", "-list", "-v", "-keystore", str(store), "-alias", props["keyAlias"], "-storepass:env", "STORE_PASS"],
        env={**os.environ, "STORE_PASS": props["storePassword"]},
        capture_output=True,
        text=True,
    )
    if result.returncode:
        sys.exit("업로드 키를 열지 못했어요. keystore.properties의 비밀번호나 별칭을 확인해 주세요. 아무것도 보내지 않았어요.")
    found = re.search(r"SHA1: ([0-9A-F:]+)", result.stdout)
    if not found or found.group(1) != expected:
        sys.exit("이 열쇠는 딱풀의 업로드 키가 아니에요. 아무것도 보내지 않았어요.")


def main():
    props_path = ROOT / "keystore.properties"
    if not props_path.exists():
        sys.exit(f"{props_path} 파일이 없어요. 열쇠가 있는 원래 폴더에서 실행해 주세요.")
    props = read_properties(props_path)
    missing = [k for k in ("storeFile", "storePassword", "keyAlias", "keyPassword") if not props.get(k)]
    if missing:
        sys.exit("keystore.properties에 빠진 칸이 있어요: " + ", ".join(missing))
    store = ROOT / props["storeFile"]
    if not store.exists():
        sys.exit(f"업로드 키 파일이 없어요: {store.name}")
    check_key(store, props)
    json_path = find_json(sys.argv[1:])
    email = service_account(json_path)["client_email"]

    secrets = {
        "UPLOAD_KEYSTORE_BASE64": base64.b64encode(store.read_bytes()).decode(),
        "UPLOAD_KEYSTORE_PASSWORD": props["storePassword"],
        "UPLOAD_KEY_ALIAS": props["keyAlias"],
        "UPLOAD_KEY_PASSWORD": props["keyPassword"],
        "PLAY_SERVICE_ACCOUNT_JSON": json_path.read_text(encoding="utf-8"),
    }
    print(f"업로드 키 확인: 맞아요\n서비스 계정 파일: {json_path}")
    if input(f"{REPO}의 비밀 칸에 {len(secrets)}개를 넣을까요? (y/n) ").strip().lower() != "y":
        sys.exit("그만두었어요. 아무것도 보내지 않았어요.")
    for name, value in secrets.items():
        if subprocess.run(["gh", "secret", "set", name, "-R", REPO], input=value, text=True, stdout=subprocess.DEVNULL).returncode:
            sys.exit(f"{name}에서 멈췄어요. `gh auth status`로 로그인을 확인하고 다시 실행해 주세요.")
        print(f"  넣음: {name}")
    print(f"\n끝났어요. 이제 Play Console에서 이 주소를 초대해 주세요:\n  {email}\n초대한 뒤에는 {json_path.name} 파일을 휴지통에 버리세요.")


main()

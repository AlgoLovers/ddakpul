#!/bin/bash
# 사용자가 GitHub에 댓글을 달 때까지 기다렸다가 알려 주고 끝난다. 규칙은 docs/backlog.md
# Claude가 뒤에서 켜 두면(run_in_background) 끝나는 순간 Claude가 깨어난다. 답을 처리한 뒤 다시 켠다.
# 아직 맡지 않은 댓글만 센다: 사용자가 썼고, Claude 표시가 없고, 👀(take)가 없는 것. 토큰은 쓰지 않는다.
set -uo pipefail
REPO=AlgoLovers/ddakpul
look() {
  gh api --paginate "repos/$REPO/issues/comments?per_page=100&since=$(date -u -v-7d +%Y-%m-%dT%H:%M:%SZ)" --jq '.[]
    | select(.user.login == "AlgoLovers" and .reactions.eyes == 0 and (.body | contains("<!-- claude -->") | not))
    | "\(.issue_url | split("/") | last)번: \(.body | gsub("\\s+"; " ") | .[0:160])"'
}
fails=0
while true; do
  if new=$(look 2>/dev/null); then fails=0; else fails=$((fails + 1)); new=""; fi
  if [ "$fails" -ge 30 ]; then echo "30분 동안 GitHub를 읽지 못했어요. 인터넷이나 로그인을 확인하세요."; exit 1; fi
  if [ -n "$new" ]; then
    # 이어서 다는 답을 한 번에 받는다: 1분 동안 늘지 않을 때까지, 길어도 5분
    for _ in 1 2 3 4 5; do sleep "${GAP:-60}"; more=$(look 2>/dev/null) || more=$new; [ "$more" = "$new" ] && break; new=$more; done
    echo "사용자의 새 답이 있어요. scripts/backlog.sh로 전체를 읽고 take부터 하세요."; echo "$new"; exit 0
  fi
  sleep 60
done

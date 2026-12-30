"""토큰이 넉넉한지 본다. 답: 넉넉 / 보통 / 부족, 그리고 까닭 한 줄. scripts/backlog.sh next가 쓴다.
이 컴퓨터의 기록(ccusage)으로 어림한다. 요금제의 한도는 알 수 없어, 예전에 가장 많이 쓴 5시간과 견준다.
"""
import json
import subprocess
import time
from datetime import datetime



def judge(five, week, minutes):
    """five, week: 쓴 비율(0~100). minutes: 5시간 창이 새로 시작될 때까지"""
    if week is not None and week >= 90:
        return "부족"
    if minutes <= 45 and five < 90 and (week or 0) < 80:
        return "넉넉"  # 곧 새 창이 열리므로 큰 일을 시작해도 된다
    if five >= 75:
        return "부족"
    return "넉넉" if five < 45 and (week or 0) < 75 else "보통"


def left():
    try:
        r = subprocess.run(["npx", "-y", "ccusage@latest", "blocks", "--json"], capture_output=True, text=True, timeout=60)
        blocks = [b for b in json.loads(r.stdout)["blocks"] if not b["isGap"]]
        most = max(b["costUSD"] for b in blocks)
        live = next((b for b in blocks if b["isActive"]), None)
        if not live:
            return "넉넉", "새 5시간이 시작됨(어림)"
        end = datetime.fromisoformat(live["endTime"].replace("Z", "+00:00")).timestamp()
        minutes, share = max(0, int((end - time.time()) / 60)), live["costUSD"] / most * 100
        return judge(share, None, minutes), f"예전에 가장 많이 쓴 5시간의 {share:.0f}%만큼 씀, {minutes}분 뒤 새로 시작(어림. 진짜 한도는 모름)"
    except Exception:
        return "보통", "남은 토큰을 알 수 없음"


if __name__ == "__main__":
    print(*left(), sep=": ")

"""GitHub 이슈와 프로젝트 보드(딱풀)로 할 일을 관리한다. 규칙은 docs/backlog.md

scripts/backlog.sh                        보드와 맞춘 뒤 지금 상황을 보여 준다
scripts/backlog.sh all                    백로그까지 모두
scripts/backlog.sh next                   남은 토큰을 보고 다음에 할 티켓을 고른다
scripts/backlog.sh move 12 "하는 중"      상태 바꾸기(백로그, 다음, 하는 중, 결정 필요, 확인 필요, 답 받음, 출시 대기)
scripts/backlog.sh done 12 "1.3.0"       완료로 닫기
scripts/backlog.sh redo 12 "글씨 더 크게"  의견을 적고 하는 중으로 돌리기
scripts/backlog.sh merge 12 15            12번을 15번에 합치고 12번은 중복으로 닫기
scripts/backlog.sh say 12 "글" 그림.png …  댓글 쓰기. 그림은 이슈 안에 바로 보인다
scripts/backlog.sh take 12                사용자의 새 댓글을 읽었다고 표시(👀)하고 `답 받음`에 둔다. 일을 맡는 창이 한다

상태의 기준은 보드의 칸이다. 이슈 라벨은 보드를 따라간다. 사용자가 카드를 끌어 옮기면 다음 실행 때 라벨과 닫힘이 맞춰진다.
"""
import base64, hashlib, json, os, subprocess, sys, tempfile

OWNER, REPO, BOARD = "AlgoLovers", "ddakpul", 4
LABELS = ["답 받음", "확인 필요", "결정 필요", "출시 대기", "하는 중", "다음"]  # 라벨이 있는 상태
STATES = LABELS + ["백로그"]
DONE = "완료"
RANKS = ["높음", "보통", "낮음"]
ASKING, HEARD = ["결정 필요", "확인 필요"], "답 받음"  # 사용자 차례인 칸, 답이 와서 Claude 차례인 칸
PICTURES = "pictures"  # 그림만 두는 가지. 앱 코드와 섞이지 않는다
MARK = "<!-- claude -->"  # Claude와 사용자가 같은 계정이라, Claude가 쓴 댓글에 붙여 구별한다


def gh(*args, send=None):
    r = subprocess.run(["gh", *args], capture_output=True, text=True, input=send)
    if r.returncode:
        sys.exit("GitHub 오류: " + r.stderr.strip())
    return r.stdout


def ask(query, **values):
    args = [x for k, v in values.items() for x in (("-F" if isinstance(v, int) else "-f"), f"{k}={v}")]
    return json.loads(gh("api", "graphql", "-f", "query=" + query, *args))["data"]


def pages(query, path):
    """100개씩 끝까지 읽는다."""
    out, after = [], None
    while True:
        node = ask(query, **({"after": after} if after else {}))
        data = node
        for key in path:
            data = data[key]
        out += data["nodes"]
        if not data["pageInfo"]["hasNextPage"]:
            return node, out
        after = data["pageInfo"]["endCursor"]


def upload(number, path):
    """그림을 작게 만들어 그림 가지에 올리고 이슈에서 보이는 글을 돌려준다."""
    if not os.path.isfile(path):
        sys.exit("그림이 없다: " + path)
    with tempfile.TemporaryDirectory() as folder:
        small = os.path.join(folder, "p.jpg")
        size = subprocess.run(["sips", "-g", "pixelWidth", "-g", "pixelHeight", path], capture_output=True, text=True).stdout
        big = max([int(line.split()[-1]) for line in size.splitlines() if "pixel" in line], default=0)
        r = subprocess.run(["sips", "-s", "format", "jpeg", "-s", "formatOptions", "85", *(["-Z", "1800"] if big > 1800 else []), path, "--out", small],
                           capture_output=True, text=True)
        if r.returncode or not os.path.isfile(small):
            sys.exit("그림을 바꾸지 못했다: " + path)
        data = open(small, "rb").read()
    name = f"{number}/{hashlib.sha1(data).hexdigest()[:12]}.jpg"
    url = f"repos/{OWNER}/{REPO}/contents/{name}"
    if subprocess.run(["gh", "api", f"{url}?ref={PICTURES}"], capture_output=True).returncode:
        gh("api", "-X", "PUT", url, "--input", "-",
           send=json.dumps({"message": f"그림 (#{number})", "branch": PICTURES, "content": base64.b64encode(data).decode()}))
    title = os.path.splitext(os.path.basename(path))[0]
    return f"**{title}**\n![{title}](https://github.com/{OWNER}/{REPO}/blob/{PICTURES}/{name}?raw=true)"


def say(number, text, pictures=()):
    body = "\n\n".join(["🤖 " + text, *(upload(number, p) for p in pictures), MARK])
    gh("issue", "comment", str(number), "--body-file", "-", send=body)


class Board:
    def __init__(self):
        head, items = pages(
            """query($after:String){user(login:"%s"){projectV2(number:%d){id
            field(name:"Status"){... on ProjectV2SingleSelectField{id options{id name}}}
            items(first:100,after:$after){pageInfo{hasNextPage endCursor} nodes{id
              fieldValueByName(name:"Status"){... on ProjectV2ItemFieldSingleSelectValue{name}}
              rank:fieldValueByName(name:"우선순위"){... on ProjectV2ItemFieldSingleSelectValue{name}}
              content{... on Issue{number}}}}}}}""" % (OWNER, BOARD),
            ["user", "projectV2", "items"],
        )
        project = head["user"]["projectV2"]
        self.id, self.field = project["id"], project["field"]["id"]
        self.options = {o["name"]: o["id"] for o in project["field"]["options"]}
        missing = [s for s in STATES + [DONE] if s not in self.options]
        if missing:
            sys.exit("보드에 칸이 없다: " + ", ".join(missing))
        # 보드에 놓인 차례대로
        self.cards = {}
        for i in items:
            if (i["content"] or {}).get("number"):
                self.cards[i["content"]["number"]] = {"id": i["id"], "state": (i["fieldValueByName"] or {}).get("name"),
                                                        "rank": (i["rank"] or {}).get("name")}
        _, found = pages(
            """query($after:String){repository(owner:"%s",name:"%s"){issues(first:100,after:$after,orderBy:{field:CREATED_AT,direction:ASC}){
            pageInfo{hasNextPage endCursor} nodes{id number title state labels(first:20){nodes{name}}
            comments(last:30){nodes{id body author{login} reactions(content:EYES){totalCount}}}}}}}""" % (OWNER, REPO),
            ["repository", "issues"],
        )
        self.issues = {i["number"]: {**i, "labels": [l["name"] for l in i["labels"]["nodes"]]} for i in found}

    def fresh(self, number):
        """아직 읽지 않은 사용자의 댓글."""
        return [c for c in self.issues[number]["comments"]["nodes"]
                if MARK not in c["body"] and (c["author"] or {}).get("login") == OWNER and not c["reactions"]["totalCount"]]

    def put(self, number, state):
        """보드의 칸을 옮긴다."""
        card = self.cards.get(number)
        if not card:
            data = ask("mutation($p:ID!,$c:ID!){addProjectV2ItemById(input:{projectId:$p,contentId:$c}){item{id}}}",
                       p=self.id, c=self.issues[number]["id"])
            card = self.cards[number] = {"id": data["addProjectV2ItemById"]["item"]["id"], "state": None, "rank": None}
        if card["state"] != state:
            ask("mutation($p:ID!,$i:ID!,$f:ID!,$o:String!){updateProjectV2ItemFieldValue(input:{projectId:$p,itemId:$i,fieldId:$f,value:{singleSelectOptionId:$o}}){projectV2Item{id}}}",
                p=self.id, i=card["id"], f=self.field, o=self.options[state])
            card["state"] = state

    def label(self, number, state):
        """이슈의 상태 라벨을 칸에 맞춘다."""
        issue, args = self.issues[number], []
        for name in LABELS:
            if name == state and name not in issue["labels"]:
                args += ["--add-label", name]
            elif name != state and name in issue["labels"]:
                args += ["--remove-label", name]
        if args:
            gh("issue", "edit", str(number), *args)
            issue["labels"] = [n for n in issue["labels"] if n not in LABELS] + ([state] if state in LABELS else [])

    def sync(self):
        for number, issue in self.issues.items():
            card = self.cards.get(number)
            have = card and card["state"]
            if issue["state"] == "CLOSED":
                want = DONE
            elif have == DONE:  # 사용자가 카드를 완료로 끌었다
                gh("issue", "close", str(number))
                issue["state"] = "CLOSED"
                want = DONE
                print(f"맞춤: {number}번을 보드에서 완료로 옮겨서 닫음")
            else:
                want = have or next((s for s in LABELS if s in issue["labels"]), "백로그")
                if want in ASKING and self.fresh(number):  # 답이 왔으니 사용자 차례가 아니다
                    want = HEARD
                    print(f"맞춤: {number}번은 답이 와서 '{HEARD}'으로")
                labels = [s for s in LABELS if s in issue["labels"]]
                if have == want and labels != ([want] if want in LABELS else []):
                    print(f"맞춤: {number}번은 보드에서 '{want}'")
            self.put(number, want)
            self.label(number, want)

    def show(self, everything):
        news = [(n, c) for n in self.issues for c in self.fresh(n)]
        if news:
            print(f"사용자의 새 댓글 {len(news)}개 (일을 맡으면 take 번호)")
            for number, comment in news:
                print(f"  {number} {self.issues[number]['title']}\n    > " + comment["body"].strip().replace("\n", "\n    > "))
        rows = {s: [] for s in STATES}
        for number, card in self.cards.items():
            issue = self.issues.get(number)
            if issue and issue["state"] == "OPEN":
                kind = ", ".join(n for n in issue["labels"] if n not in LABELS) or "분류 없음"
                rows[card["state"]].append(f"  {number} [{card['rank'] or '보통'} · {kind}] {issue['title']}")
        for state in STATES:
            print(f"{state} {len(rows[state])}개")
            if state != "백로그" or everything:
                print("\n".join(rows[state]) or "  없음")
        if rows[HEARD]:
            print(f"! 답 받음 {len(rows[HEARD])}개: 먼저 처리하고 옮긴다(하는 중, 출시 대기, 다시 결정 필요, 백로그, done)")
        if len(rows["확인 필요"]) >= 5:
            print("! 확인할 것이 5개 이상: 새 일보다 확인을 먼저 받는다")
        if len(rows["다음"]) > 5:
            print("! 다음이 5개를 넘음: 백로그로 돌린다")


def choose(board):
    """남은 토큰에 맞춰 `다음` 칸에서 고른다. 비었거나 크기가 맞는 것이 없으면 백로그의 작은 일을 권한다."""
    from token_left import left
    state, note = left()
    print(f"토큰 {state}: {note}")
    news = [n for n in board.issues if board.fresh(n)]
    if news:
        return print("먼저 할 일: 사용자의 새 댓글 " + ", ".join(f"{n}번" for n in news))
    heard = [n for n in board.cards if board.cards[n]["state"] == HEARD]
    if heard:
        return print("먼저 할 일: 답을 받고 아직 옮기지 않은 " + ", ".join(f"{n}번" for n in heard))
    has = lambda n, label: label in board.issues[n]["labels"]
    order = [n for n in board.cards if n in board.issues and board.issues[n]["state"] == "OPEN" and not has(n, "기다림")]
    order.sort(key=lambda n: RANKS.index(board.cards[n]["rank"]) if board.cards[n]["rank"] in RANKS else 1)  # 같은 우선순위는 보드 차례대로
    ready = [n for n in order if board.cards[n]["state"] == "다음"]
    spare = [n for n in order if board.cards[n]["state"] == "백로그"]
    if state == "넉넉":  # 큰 일부터. 같은 크기 안에서는 보드의 차례대로
        picks = [n for n in ready if has(n, "큰 일")] + [n for n in ready if not has(n, "큰 일")]
    elif state == "부족":
        picks = [n for n in ready + spare if has(n, "작은 일")]
    else:
        picks = ready
    faults = [n for n in ready if has(n, "버그")]  # `다음`에 올린 고장은 토큰과 상관없이 먼저
    picks = list(dict.fromkeys(faults + picks))
    if not picks:
        return print("지금 꺼낼 티켓이 없다")
    for n in picks[:3]:
        print(f"  {n} [{board.cards[n]['state']} · {', '.join(l for l in board.issues[n]['labels'] if l not in LABELS)}] {board.issues[n]['title']}")


def main(args):
    command = args[0] if args else "show"
    if command == "next":
        board = Board()
        board.sync()
        return choose(board)
    if command in ("show", "all"):
        board = Board()
        board.sync()
        return board.show(command == "all")
    sizes = {"move": 3, "done": 3, "redo": 3, "take": 2, "merge": 3}
    if len(args) < 2 or not args[1].isdigit() or (len(args) < 3 if command == "say" else len(args) != sizes.get(command)):
        sys.exit(__doc__)
    number, text = int(args[1]), args[2] if len(args) > 2 else ""
    if command == "say":
        say(number, text, args[3:])
        return print(f"{number}번에 댓글을 씀")
    if command == "move" and text not in STATES:
        sys.exit(f"모르는 상태: {text} ({', '.join(STATES)})")
    board = Board()
    if number not in board.issues:
        sys.exit(f"{number}번 이슈가 없다")
    if command == "merge":
        into = int(text) if text.isdigit() else 0
        if into == number or into not in board.issues or "CLOSED" in (board.issues[number]["state"], board.issues[into]["state"]):
            sys.exit("열려 있는 두 티켓의 번호를 적는다")
        if board.fresh(number):
            sys.exit(f"{number}번에 읽지 않은 댓글이 있다. 먼저 처리한다")
        old, new = board.issues[number], board.issues[into]
        body = json.loads(gh("issue", "view", str(into), "--json", "body"))["body"].rstrip()
        head = "**함께 합친 티켓**"
        body += ("" if head in body else "\n\n" + head) + f"\n- #{number} {old['title']}"
        gh("issue", "edit", str(into), "--body-file", "-", send=body)
        say(number, f"비슷한 일이라 #{into}에 합쳤어요. 내용과 그림은 그대로 남아 있고, 이어지는 소식은 #{into}에서 알려 드려요.")
        ask("mutation($i:ID!,$d:ID!){closeIssue(input:{issueId:$i,stateReason:DUPLICATE,duplicateIssueId:$d}){clientMutationId}}", i=old["id"], d=new["id"])
        board.put(number, DONE)
        board.label(number, DONE)
        return print(f"{number}번을 {into}번에 합침")
    if command == "take":
        news = board.fresh(number)
        for comment in news:
            ask("mutation($i:ID!){addReaction(input:{subjectId:$i,content:EYES}){clientMutationId}}", i=comment["id"])
        if news and (board.cards.get(number) or {}).get("state") in ASKING:
            board.put(number, HEARD)
            board.label(number, HEARD)
        return print(f"{number}번의 새 댓글 {len(news)}개를 맡음. 처리하면 바로 move나 done으로 옮긴다")
    closed = board.issues[number]["state"] == "CLOSED"
    if command == "move" and closed:
        sys.exit(f"{number}번은 닫혀 있다. 다시 하려면 redo")
    if command == "done":
        board.put(number, DONE)
        say(number, "완료: " + text)
        if not closed:
            gh("issue", "close", str(number))
        board.label(number, DONE)
        return print(f"{number}번 완료")
    state = text if command == "move" else "하는 중"
    if command == "redo":
        say(number, "다시: " + text)
        if closed:
            gh("issue", "reopen", str(number))
    board.put(number, state)
    board.label(number, state)
    print(f"{number}번 → {state}")


main(sys.argv[1:])

#!/usr/bin/env python3
import argparse
import json
import random
import sys
import time
import urllib.parse
import urllib.request
from dataclasses import dataclass, asdict
from datetime import datetime
from pathlib import Path


@dataclass
class CaseResult:
    case_type: str
    external_message_id: str
    content: str
    success: bool
    latency_ms: int
    status_code: int
    reply: str
    timestamp: str


def post_debug_command(base_url: str, wechat_id: str, content: str, external_message_id: str, timeout: float):
    query = urllib.parse.urlencode(
        {
            "wechatId": wechat_id,
            "content": content,
            "externalMessageId": external_message_id,
        }
    )
    url = f"{base_url.rstrip('/')}/api/v1/schedules/wechat/debug?{query}"
    req = urllib.request.Request(url=url, method="POST")
    start = time.time()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            body = resp.read().decode("utf-8")
            latency_ms = int((time.time() - start) * 1000)
            return resp.status, body, latency_ms
    except Exception as ex:
        latency_ms = int((time.time() - start) * 1000)
        return 599, str(ex), latency_ms


def get_health(base_url: str, timeout: float):
    url = f"{base_url.rstrip('/')}/actuator/health"
    req = urllib.request.Request(url=url, method="GET")
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.status, resp.read().decode("utf-8")


def parse_reply(raw_body: str) -> str:
    try:
        obj = json.loads(raw_body)
        if isinstance(obj, dict):
            return str(obj.get("data", ""))
    except Exception:
        return raw_body
    return raw_body


def build_case_plan(index: int, duplicate_every: int, disorder_every: int):
    if duplicate_every > 0 and index % duplicate_every == 0:
        return "duplicate"
    if disorder_every > 0 and index % disorder_every == 0:
        return "out_of_order"
    return "normal"


def main():
    parser = argparse.ArgumentParser(description="Wechat channel acceptance runner")
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--wechat-id", required=True)
    parser.add_argument("--duration-minutes", type=int, default=1)
    parser.add_argument("--interval-seconds", type=float, default=5.0)
    parser.add_argument("--timeout-seconds", type=float, default=5.0)
    parser.add_argument("--duplicate-every", type=int, default=5)
    parser.add_argument("--disorder-every", type=int, default=7)
    parser.add_argument("--output-dir", default="tmp/wechat-acceptance")
    parser.add_argument("--message", default="开始 写周报")
    args = parser.parse_args()

    output_dir = Path(args.output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)
    started_at = datetime.now().strftime("%Y%m%d-%H%M%S")
    report_file = output_dir / f"report-{started_at}.json"
    sample_file = output_dir / f"samples-{started_at}.jsonl"
    health_file = output_dir / f"health-{started_at}.jsonl"

    total_rounds = max(1, int((args.duration_minutes * 60) / args.interval_seconds))
    results = []
    duplicate_expected = 0
    duplicate_confirmed = 0
    failed = 0
    silent_loss = 0
    latencies = []
    last_normal_id = None
    disorder_pool = []

    print(f"[INFO] total_rounds={total_rounds}, interval={args.interval_seconds}s")
    for i in range(1, total_rounds + 1):
        case_type = build_case_plan(i, args.duplicate_every, args.disorder_every)
        if case_type == "duplicate" and last_normal_id:
            external_message_id = last_normal_id
            duplicate_expected += 1
        elif case_type == "out_of_order" and disorder_pool:
            external_message_id = disorder_pool.pop(0)
        else:
            external_message_id = f"msg-{i:06d}"
            disorder_pool.append(external_message_id)
            if len(disorder_pool) > 5:
                random.shuffle(disorder_pool)
            last_normal_id = external_message_id
            case_type = "normal"

        status_code, body, latency_ms = post_debug_command(
            base_url=args.base_url,
            wechat_id=args.wechat_id,
            content=args.message,
            external_message_id=external_message_id,
            timeout=args.timeout_seconds,
        )
        reply = parse_reply(body)
        success = status_code == 200 and bool(reply.strip())
        if not success:
            failed += 1
        if status_code == 200 and not reply.strip():
            silent_loss += 1
        if case_type == "duplicate" and "已处理，已忽略重复请求" in reply:
            duplicate_confirmed += 1
        latencies.append(latency_ms)

        result = CaseResult(
            case_type=case_type,
            external_message_id=external_message_id,
            content=args.message,
            success=success,
            latency_ms=latency_ms,
            status_code=status_code,
            reply=reply,
            timestamp=datetime.now().isoformat(),
        )
        results.append(result)
        with sample_file.open("a", encoding="utf-8") as f:
            f.write(json.dumps(asdict(result), ensure_ascii=False) + "\n")

        try:
            hs, hb = get_health(args.base_url, args.timeout_seconds)
            with health_file.open("a", encoding="utf-8") as f:
                f.write(json.dumps({"status": hs, "body": hb, "ts": datetime.now().isoformat()}, ensure_ascii=False) + "\n")
        except Exception as ex:
            with health_file.open("a", encoding="utf-8") as f:
                f.write(json.dumps({"status": 599, "body": str(ex), "ts": datetime.now().isoformat()}, ensure_ascii=False) + "\n")

        print(
            f"[{i}/{total_rounds}] type={case_type} msgId={external_message_id} "
            f"status={status_code} latency={latency_ms}ms success={success}"
        )
        time.sleep(args.interval_seconds)

    latencies_sorted = sorted(latencies)
    p95_index = min(len(latencies_sorted) - 1, max(0, int(len(latencies_sorted) * 0.95) - 1))
    report = {
        "started_at": started_at,
        "base_url": args.base_url,
        "wechat_id": args.wechat_id,
        "total": len(results),
        "failed": failed,
        "silent_loss": silent_loss,
        "duplicate_expected": duplicate_expected,
        "duplicate_confirmed": duplicate_confirmed,
        "latency_ms_avg": int(sum(latencies) / len(latencies)) if latencies else 0,
        "latency_ms_p95": latencies_sorted[p95_index] if latencies_sorted else 0,
        "pass_criteria": {
            "no_silent_loss": silent_loss == 0,
            "duplicate_handled": duplicate_confirmed == duplicate_expected,
            "request_success_rate_ge_99pct": (len(results) - failed) / len(results) >= 0.99 if results else False,
        },
        "files": {
            "samples": str(sample_file),
            "health": str(health_file),
        },
    }
    report["all_passed"] = all(report["pass_criteria"].values())

    with report_file.open("w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=2)

    print(f"[DONE] report={report_file}")
    print(json.dumps(report, ensure_ascii=False, indent=2))
    if not report["all_passed"]:
        sys.exit(1)


if __name__ == "__main__":
    main()

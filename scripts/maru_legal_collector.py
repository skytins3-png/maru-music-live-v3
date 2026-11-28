#!/usr/bin/env python3
"""MARU legally conservative automated metadata collector.

A *tiny* curated API registry, not an unrestricted crawler.
Fail closed for unknown rights, robots errors, redirects, auth and network failures.
Never store source HTML, abstracts, article texts, images or blocked payloads.
"""
from __future__ import annotations

import datetime as dt
import ipaddress
import json
import os
import socket
import time
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode, urlsplit
from urllib.request import Request, build_opener, HTTPRedirectHandler
from urllib.robotparser import RobotFileParser

AGENT = "MARULegalCollector/1.0 (+https://github.com/skytins3-png/maru-music-live-v3)"
# Reviewed registry: Crossref's bibliographic *metadata* is largely CC0/public domain.
# Do not copy publisher-supplied abstracts or linked articles.
SOURCES = {
    "wikidata": {
        "host": "www.wikidata.org",
        "endpoint": "/w/api.php",
        "rights": "Wikidata structured entity data CC0; no Wikipedia article text",
        "policy": "https://www.wikidata.org/wiki/Wikidata:Licensing",
        "query": {"action":"wbsearchentities","search":"music","language":"en","format":"json",
                  "limit":"4","maxlag":"5"},
    },
    "crossref": {
        "host": "api.crossref.org",
        "endpoint": "/works",
        "rights": "Crossref bibliographic metadata (generally CC0); no abstracts/full-text",
        "policy": "https://www.crossref.org/documentation/retrieve-metadata/",
        "query": {"query.title": "music", "rows": "4", "select": "DOI,title,publisher,published,URL"},
    }
}
MAX_RESPONSE = 400_000
TIMEOUT = 12
MIN_INTERVAL = 2.0
class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None

OPENER = build_opener(NoRedirect)

def safe_host(host: str) -> bool:
    # HTTPS allowlist and DNS validation, including protection against private IPs.
    if host not in {s["host"] for s in SOURCES.values()}:
        return False
    try:
        answers = socket.getaddrinfo(host, 443, type=socket.SOCK_STREAM)
        return bool(answers) and all(ipaddress.ip_address(x[4][0]).is_global for x in answers)
    except (OSError, ValueError):
        return False

def request_bytes(url: str, mime: str, max_bytes: int=MAX_RESPONSE) -> bytes:
    u = urlsplit(url)
    if u.scheme != "https" or not u.hostname or not safe_host(u.hostname) or u.port is not None:
        raise ValueError("blocked_url")
    headers = {"User-Agent": AGENT, "Accept": mime}
    req = Request(url, headers=headers)
    with OPENER.open(req, timeout=TIMEOUT) as response:
        if response.status != 200:
            raise ValueError("unexpected_status")
        actual = urlsplit(response.geturl())
        if actual.scheme != "https" or actual.hostname != u.hostname:
            raise ValueError("redirect_blocked")
        data = response.read(max_bytes+1)
        if len(data)>max_bytes:
            raise ValueError("response_too_large")
        return data

def allowed_by_robots(host: str, path: str) -> bool:
    try:
        text = request_bytes("https://"+host+"/robots.txt", "text/plain", 100_000).decode("utf-8-sig")
        parser=RobotFileParser()
        parser.parse(text.splitlines())
        return bool(parser.can_fetch("MARULegalCollector", "https://"+host+path))
    except HTTPError as exc:
        # RFC 9309: robots.txt HTTP 404/410 means no robots rules exist;
        # it does not by itself grant copyright or reuse permission.
        return exc.code in (404,410)
    except (URLError, TimeoutError, UnicodeError, ValueError, OSError):
        return False   # Unknown failure: fail closed.

def summarize_crossref(payload: dict) -> list[dict]:
    works = payload.get("message", {}).get("items", [])
    if not isinstance(works, list):
        return []
    out=[]
    for work in works[:4]:
        if not isinstance(work,dict):continue
        doi=work.get("DOI","")
        if not isinstance(doi,str) or not doi.startswith("10.") or len(doi)>200:continue
        titles=work.get("title")
        title=titles[0] if isinstance(titles,list) and titles and isinstance(titles[0],str) else ""
        publisher=work.get("publisher","")
        if not isinstance(publisher,str):publisher=""
        out.append({"source":"Crossref","doi":doi[:200],"title":title[:240],
                    "publisher":publisher[:120],"record_url":"https://doi.org/"+doi[:200],
                    "rights":"bibliographic metadata only (CC0/factual); linked full text not copied"})
    return out

def summarize_wikidata(payload: dict) -> list[dict]:
    entities=payload.get("search",[])
    if not isinstance(entities,list):return []
    out=[]
    for entity in entities[:4]:
        if not isinstance(entity,dict):continue
        eid=entity.get("id","")
        if not isinstance(eid,str) or not eid.startswith("Q") or not eid[1:].isdigit():continue
        label=entity.get("label","")
        description=entity.get("description","")
        if not isinstance(label,str):label=""
        if not isinstance(description,str):description=""
        out.append({"source":"Wikidata","entity_id":eid,"label":label[:240],
                    "description":description[:240],
                    "record_url":"https://www.wikidata.org/wiki/"+eid,
                    "rights":"Wikidata structured data CC0; Wikipedia article text excluded"})
    return out

def collect() -> dict:
    log={"checked_at_utc":dt.datetime.now(dt.timezone.utc).isoformat(),"mode":"fail-closed",
         "rights_notice":"Metadata only. Site ToS and jurisdiction may require further review.",
         "items":[],"decisions":[],"upgrade_suggestions":[]}
    for name,source in SOURCES.items():
        host=source["host"]
        endpoint=source["endpoint"]
        # Robots is an access gate, *not* copyright permission.
        if not allowed_by_robots(host,endpoint):
            log["decisions"].append({"source":name,"status":"blocked","reason":"robots_unavailable_or_disallowed"})
            log["upgrade_suggestions"].append("Review "+name+" official API access rules; never bypass robots.")
            continue
        url="https://"+host+endpoint+"?"+urlencode(source["query"])
        try:
            data=request_bytes(url,"application/json")
            obj=json.loads(data)
            items=summarize_crossref(obj) if name=="crossref" else summarize_wikidata(obj)
            log["items"].extend(items)
            log["decisions"].append({"source":name,"status":"metadata_only","count":len(items),"policy":source["policy"]})
        except (HTTPError,URLError,TimeoutError,OSError,ValueError,json.JSONDecodeError) as exc:
            # Never store fetched response, rejected text or secrets.
            reason=("HTTP_"+str(exc.code)) if isinstance(exc,HTTPError) else type(exc).__name__
            log["decisions"].append({"source":name,"status":"blocked","reason":reason})
            log["upgrade_suggestions"].append("Check API connectivity, license and rate limits before retry.")
        time.sleep(MIN_INTERVAL)
    return log

def main():
    target=Path(os.environ.get("MARU_REPORT","maru_crawl_report.json"))
    target.parent.mkdir(parents=True, exist_ok=True)
    result=collect()
    target.write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding="utf-8")
    print("MARU legal metadata collection:",len(result["items"]),"records",
          "decisions:",[(x["source"],x["status"]) for x in result["decisions"]])
    # 0 items does not signal success of collection; report makes that explicit.
if __name__=="__main__":main()

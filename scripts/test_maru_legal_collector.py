#!/usr/bin/env python3
import unittest
from unittest.mock import patch
from urllib.error import HTTPError
import maru_legal_collector as c

class LegalCollectionTest(unittest.TestCase):
    def test_allowlist_rejects_unknown_domains(self):
        self.assertFalse(c.safe_host("localhost"))
        self.assertFalse(c.safe_host("example.com"))
    def test_unknown_robots_fail_closed(self):
        with patch.object(c,"request_bytes",side_effect=OSError("network down")):
            self.assertFalse(c.allowed_by_robots("api.crossref.org","/works"))
    def test_robots_403_blocks(self):
        e=HTTPError("https://api.crossref.org/robots.txt",403,"Forbidden",{},None)
        with patch.object(c,"request_bytes",side_effect=e):
            self.assertFalse(c.allowed_by_robots("api.crossref.org","/works"))
    def test_robots_404_is_missing(self):
        e=HTTPError("https://api.crossref.org/robots.txt",404,"Not Found",{},None)
        with patch.object(c,"request_bytes",side_effect=e):
            self.assertTrue(c.allowed_by_robots("api.crossref.org","/works"))
    def test_disallow_robots(self):
        with patch.object(c,"request_bytes",return_value=b"User-agent: *\nDisallow: /works\n"):
            self.assertFalse(c.allowed_by_robots("api.crossref.org","/works"))
    def test_metadata_only_no_abstract_leak(self):
        raw={"message":{"items":[{"DOI":"10.1/test","title":["A Title"],"publisher":"Test Pub",
            "abstract":"SECRET RIGHTS RESTRICTED DATA","link":[{"URL":"https://private/secret"}]}]}}
        result=c.summarize_crossref(raw)
        text=str(result)
        self.assertEqual(len(result),1)
        self.assertNotIn("SECRET",text)
        self.assertNotIn("private",text)
        self.assertIn("doi",result[0])
    def test_wikidata_only_cc0_structured_fields(self):
        data={"search":[{"id":"Q1","label":"music","description":"art form",
                          "match":{"text":"SECRET ARTICLE FULL TEXT"}}]}
        out=c.summarize_wikidata(data)
        self.assertEqual(len(out),1)
        self.assertEqual(out[0]["entity_id"],"Q1")
        self.assertNotIn("SECRET",str(out))
    def test_blocked_site_stores_no_payload(self):
        with patch.object(c,"allowed_by_robots",return_value=False):
            result=c.collect()
        self.assertFalse(result["items"])
        self.assertEqual(result["decisions"][0]["status"],"blocked")
        self.assertFalse(any("SECRET" in str(x) for x in result.values()))
if __name__=="__main__":unittest.main()

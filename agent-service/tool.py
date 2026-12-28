import asyncio
import os

import httpx2
from dotenv import load_dotenv
from mcp import Client
from mcp.client.streamable_http import streamable_http_client

from login import get_token

load_dotenv()

MCP_URL = os.getenv("MCP_URL", "http://localhost:9081/mcp")
TIMEOUT_SECONDS = 15


async def run_tool(name, args):
    headers = {"Authorization": f"Bearer {get_token()}"}

    async with httpx2.AsyncClient(headers=headers, timeout=TIMEOUT_SECONDS) as http:
        transport = streamable_http_client(MCP_URL, http_client=http)
        async with Client(transport, read_timeout_seconds=TIMEOUT_SECONDS) as client:
            answer = await client.call_tool(name, args)

    if answer.is_error:
        raise RuntimeError(f"Tool {name} failed")
    if not answer.content:
        raise RuntimeError(f"Tool {name} returned nothing")
    return answer.content[0].text


if __name__ == "__main__":
    print(asyncio.run(run_tool("merchant_details", {"caseId": 1})))



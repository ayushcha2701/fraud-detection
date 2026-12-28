import os 
import httpx
from dotenv import load_dotenv

load_dotenv()

TOKEN_URL = "http://localhost:9084/realms/fraud/protocol/openid-connect/token"

def get_token():
    reply = httpx.post(TOKEN_URL, data={
        "grant_type": "client_credentials",
        "client_id": "agent-service",
        "client_secret": os.environ["AGENT_CLIENT_SECRET"],
    })
    reply.raise_for_status()
    return reply.json()["access_token"]

if __name__ == "__main__":
    print(len(get_token()))
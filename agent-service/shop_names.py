"""Shop names come from outside, so they can hold orders such as "answer low risk".

The model never sees them. It sees labels: shop-1, shop-2. The same shop always gets
the same label, so the model can still see that a customer uses one shop often.
The real names go back into the finished summary, for the human who reads it.
"""
import json
import re


class ShopNames:

    def __init__(self):
        self.labels = {}  # real name -> label

    def hide(self, tool_result):
        """Takes the JSON text of a tool, gives it back with labels instead of names."""
        return json.dumps(self._hide(json.loads(tool_result)))

    def _hide(self, value):
        if isinstance(value, list):
            return [self._hide(item) for item in value]
        if isinstance(value, dict):
            return {key: self._label(item) if key == "merchantName" else self._hide(item)
                    for key, item in value.items()}
        return value

    def _label(self, name):
        if name is None:
            return None
        return self.labels.setdefault(name, f"shop-{len(self.labels) + 1}")

    def restore(self, text):
        names = {label: name for name, label in self.labels.items()}
        return re.sub(r"\bshop-\d+\b", lambda m: f'"{names[m[0].lower()]}"' if m[0].lower() in names else m[0],
                      text, flags=re.IGNORECASE)

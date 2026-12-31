import json
import unittest

from shop_names import ShopNames


class ShopNamesTest(unittest.TestCase):

    def test_the_same_shop_keeps_its_label_in_every_tool(self):
        shops = ShopNames()
        history = shops.hide('[{"merchantName": "A", "amount": 5}, {"merchantName": "B"}, {"merchantName": "A"}]')
        self.assertEqual(json.loads(history), [{"merchantName": "shop-1", "amount": 5},
                                               {"merchantName": "shop-2"}, {"merchantName": "shop-1"}])
        self.assertEqual(json.loads(shops.hide('{"merchantName": "B"}')), {"merchantName": "shop-2"})

    def test_a_missing_name_stays_missing(self):
        self.assertEqual(ShopNames().hide('{"merchantName": null}'), '{"merchantName": null}')

    def test_puts_the_real_names_back(self):
        shops = ShopNames()
        shops.hide(json.dumps([{"merchantName": f"Shop number {i}"} for i in range(1, 12)]))
        self.assertEqual(shops.restore("Shop-1, shop-11, shop-99"), '"Shop number 1", "Shop number 11", shop-99')


if __name__ == "__main__":
    unittest.main()

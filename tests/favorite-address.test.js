const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const pending = [];
const context = vm.createContext({
    AMap: {
        plugin(name, ready) { assert.equal(name, 'AMap.Geocoder'); ready(); },
        Geocoder: class {
            getAddress(coords, callback) { pending.push({ coords, callback }); }
        }
    }
});
context.window = context;
vm.runInContext(fs.readFileSync(__dirname + '/../v1.3/address.js', 'utf8'), context);
context.lookupFavorite(1, 120, 30);
assert.deepEqual([...pending[0].coords], [120, 30]);
context.lookupFavorite(2, 121, 31);
const address = '上海市黄浦区人民大道200号';
pending[1].callback('complete', { regeocode: { formattedAddress: address } });
pending[0].callback('error', {});
assert.equal(context.favoriteResult.address, address);
context.lookupFavorite(3, 122, 32);
pending[2].callback('no_data', {});
assert.equal(context.favoriteResult.address, '');

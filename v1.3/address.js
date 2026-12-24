// The native list requests one address at a time. Ignore late results after a timeout.
var favoriteResult = null;
function lookupFavorite(id, lng, lat) {
    favoriteResult = {id: id, address: null};
    function finish(address) {
        if (favoriteResult.id === id) favoriteResult.address = address;
    }
    var attempts = 0;
    function start() {
        if (favoriteResult.id !== id) return;
        if (!window.AMap || !AMap.plugin) {
            if (++attempts > 15) return finish("");
            setTimeout(start, 300);
            return;
        }
        AMap.plugin('AMap.Geocoder', function () {
            if (favoriteResult.id !== id) return;
            new AMap.Geocoder().getAddress([lng, lat], function (status, result) {
                var data = status === 'complete' && result && result.regeocode;
                finish(data && data.formattedAddress || '');
            });
        });
    }
    start();
}

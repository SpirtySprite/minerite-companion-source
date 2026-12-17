import java.awt.image.BufferedImage;
import java.util.*;

class Minerals extends Tiles {
    record Metal(String id,int[] tones){
        Metal(String id,String tones){this(id,pal(tones));}
    }
    static final Metal[] RANKS={
        new Metal("peu_commun",SAMPLE[0]),
        new Metal("rare",SAMPLE[1]),
        new Metal("super_rare","131f55 1d37a7 244cd2 397afa 75abff cde6ff"),
        new Metal("epique",SAMPLE[2]),
        new Metal("elite",SAMPLE[4]),
        new Metal("legendaire","674411 996111 c49a1f f0d629 fdf778 fffac6"),
        new Metal("mythique","371139 70237e 9436aa c44ace e894ed ffe3f7"),
        new Metal("antique","472620 814730 ad6843 d99964 f7c698 ffe8c4"),
        new Metal("ancestral","54153f 9b2357 c93377 f2549c ff93c2 ffedf6"),
        new Metal("ultime","842509 c24a09 e9770b ffaa16 ffce59 fff6b4"),
        new Metal("astral","1c165b 3825a9 5645bf 8365ee b298ff e5ddff"),
        new Metal("celeste","23476a 4484ad 6fbfdc a8ecff d7fbff ffffff"),
        new Metal("divin","795434 b8895a e2bc7d ffe6ac fff7ce fffffb"),
        new Metal("primordial","662d66 b254ac d872c5 f596ec ffb6f4 fff0fc"),
        new Metal("astrallyth","083c49 086965 199b91 21d8be 74f7d8 d7fff4"),
        new Metal("excellyth","430c5c 82079f b21ab9 e239d7 ff85ea ffd7f1"),
        new Metal("nebullyth","5c0c2e 971444 bc214d ea3c6b ff8095 ffc2c8"),
        new Metal("pulsar",SAMPLE[3]),
        new Metal("spectral","0c2550 164484 1967ae 378ed9 78c1f3 dbf8ff"),
        new Metal("void","0e0a1e 1b122d 46246e 7441a6 b086df efe5ff")
    };
    static final Metal[] RAW={
        new Metal("coal","070709 101012 1e1e21 29292c 5d5d61 939398"),
        new Metal("copper","68342c 914236 bb6949 e68058 f59d73 ffcca3"),
        new Metal("iron","4b3631 815845 986a57 d39e84 eebfa4 ffdcca"),
        new Metal("gold","81451a ba7b14 eca90e ffd626 ffe783 fffbd7"),
        new Metal("lapis","0f1f42 1c3277 20408e 315bbb 5e87ef a4beff"),
        new Metal("redstone","510c0e 870a0f b1060f ec181e ff5646 ffa588"),
        new Metal("emerald","034423 007131 099045 21d850 67f778 d2ffd4"),
        new Metal("diamond","034958 147b88 28b6b8 51ebe4 9dfcf0 e6ffff"),
        new Metal("quartz","643e35 8e6354 b79988 e7d6c6 f1eee5 ffffff"),
        new Metal("ancient_debris","29161c 422a29 60423e 805f53 b28d76 eac5a5"),
        new Metal("amethyst","291c48 432c71 6444a5 9068db c99cff ffe5ff")
    };
    static final String DEEP="""
            2332211233333322
            3333344333233333
            4443333333222223
            3322211123333333
            2233333333334443
            3344443333333333
            2333322212222212
            4333333333444433
            3321122333333333
            2222333333332222
            3344433443333333
            4333333333334444
            3322222212223333
            2233333333333222
            3344444333333333
            4433333333322344
            """;
    static final String RACK="""
            2333221343322233
            4333322334333344
            2233423343333333
            3223333233322112
            3312233333232233
            4432334332333344
            3433343333323443
            3321343221334333
            3322233222332323
            3233333333343332
            3334422113443333
            2344322333433322
            3333333343322233
            1122333433313332
            3334333322233443
            3343322333443333
            """;
    static final String END="""
            2333333444433322
            3333344444332233
            3444333333223333
            4333322333333344
            3332223344223333
            4433333443332233
            3344444333333444
            3333322233444433
            3322233333333333
            4433333344333222
            3344444433322333
            3333333333333444
            2333322333444333
            3344333333333222
            3333433344223333
            4333333333333344
            """;
    static final int[] SLATE=pal("191b20 29292f 313236 38393e 414248 4b4c53"),
        BASALT=pal("211b20 302a2c 3e3436 473d3e 524746 635050"),
        ASH=pal("2f2c29 474443 525050 5e5e5a 696760 79776f");
    static final String BANDS="""
            1333332211112222
            3444433322333333
            3332222223444433
            2211112233333222
            1223221112222211
            3344333221111233
            4322334433333334
            2222223344444322
            1112333222222211
            2333443332211222
            3443322344333333
            3222222333344422
            1112221112222221
            3333344333333322
            3444333322344433
            3222222212222223
            """;
}

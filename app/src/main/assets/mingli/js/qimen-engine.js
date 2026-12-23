var QimenEngine = (() => {
  var __defProp = Object.defineProperty;
  var __getOwnPropDesc = Object.getOwnPropertyDescriptor;
  var __getOwnPropNames = Object.getOwnPropertyNames;
  var __hasOwnProp = Object.prototype.hasOwnProperty;
  var __export = (target, all) => {
    for (var name in all)
      __defProp(target, name, { get: all[name], enumerable: true });
  };
  var __copyProps = (to, from, except, desc) => {
    if (from && typeof from === "object" || typeof from === "function") {
      for (let key of __getOwnPropNames(from))
        if (!__hasOwnProp.call(to, key) && key !== except)
          __defProp(to, key, { get: () => from[key], enumerable: !(desc = __getOwnPropDesc(from, key)) || desc.enumerable });
    }
    return to;
  };
  var __toCommonJS = (mod) => __copyProps(__defProp({}, "__esModule", { value: true }), mod);

  // entry.ts
  var entry_exports = {};
  __export(entry_exports, {
    detectSpecialPatterns: () => detectSpecialPatterns,
    generateQimenChart: () => generateQimenChart,
    getAllJiGe: () => getAllJiGe,
    getAllXiongGe: () => getAllXiongGe,
    getChangSheng: () => getChangSheng,
    getDoorDetail: () => getDoorDetail,
    getGeJuByName: () => getGeJuByName,
    getGodDetail: () => getGodDetail,
    getPalaceChangSheng: () => getPalaceChangSheng,
    getPalaceDetail: () => getPalaceDetail,
    getPalaceKeYing: () => getPalaceKeYing,
    getShenJiangDetail: () => getShenJiangDetail,
    getShiGanKeYing: () => getShiGanKeYing,
    getStarDetail: () => getStarDetail,
    getYongShen: () => getYongShen,
    getYunChouPatterns: () => getYunChouPatterns,
    getZhiFuKeYing: () => getZhiFuKeYing,
    isYangDunTerm: () => isYangDunTerm,
    maoShanJu: () => maoShanJu,
    nianJiaGenerate: () => nianJiaGenerate,
    riJiaGenerate: () => riJiaGenerate,
    shiJiaGenerate: () => shiJiaGenerate,
    yueJiaGenerate: () => yueJiaGenerate,
    zhiRunJu: () => zhiRunJu
  });

  // src/engines/shared.ts
  var STEMS = ["\u7532", "\u4E59", "\u4E19", "\u4E01", "\u620A", "\u5DF1", "\u5E9A", "\u8F9B", "\u58EC", "\u7678"];
  var BRANCHES = ["\u5B50", "\u4E11", "\u5BC5", "\u536F", "\u8FB0", "\u5DF3", "\u5348", "\u672A", "\u7533", "\u9149", "\u620C", "\u4EA5"];
  function gzIndex(stem, branch) {
    const si = STEMS.indexOf(stem);
    const bi = BRANCHES.indexOf(branch);
    if (si === -1 || bi === -1) return -1;
    for (let n = 0; n < 60; n++) {
      if (n % 10 === si && n % 12 === bi) return n;
    }
    return -1;
  }
  function gzFromIndex(n) {
    return {
      stem: STEMS[n % 10],
      branch: BRANCHES[n % 12]
    };
  }
  var XUN_SHOU_TABLE = [
    { xunShou: "\u7532\u5B50", liuYi: "\u620A", palace: 1, zhiFuStar: "\u5929\u84EC", zhiShiDoor: "\u4F11\u95E8" },
    { xunShou: "\u7532\u620C", liuYi: "\u5DF1", palace: 2, zhiFuStar: "\u5929\u82AE", zhiShiDoor: "\u6B7B\u95E8" },
    { xunShou: "\u7532\u7533", liuYi: "\u5E9A", palace: 3, zhiFuStar: "\u5929\u51B2", zhiShiDoor: "\u4F24\u95E8" },
    { xunShou: "\u7532\u5348", liuYi: "\u8F9B", palace: 4, zhiFuStar: "\u5929\u8F85", zhiShiDoor: "\u675C\u95E8" },
    { xunShou: "\u7532\u8FB0", liuYi: "\u58EC", palace: 5, zhiFuStar: "\u5929\u79BD", zhiShiDoor: "\u6B7B\u95E8" },
    // 天禽寄坤2,值使寄死门
    { xunShou: "\u7532\u5BC5", liuYi: "\u7678", palace: 6, zhiFuStar: "\u5929\u5FC3", zhiShiDoor: "\u5F00\u95E8" }
  ];
  function findXunShou(stem, branch) {
    const idx = gzIndex(stem, branch);
    if (idx === -1) return XUN_SHOU_TABLE[0];
    const xunIdx = Math.floor(idx / 10);
    return XUN_SHOU_TABLE[xunIdx];
  }
  var PALACE_TO_STAR = {
    1: "\u5929\u84EC",
    2: "\u5929\u82AE",
    3: "\u5929\u51B2",
    4: "\u5929\u8F85",
    5: "\u5929\u79BD",
    6: "\u5929\u5FC3",
    7: "\u5929\u67F1",
    8: "\u5929\u4EFB",
    9: "\u5929\u82F1"
  };
  var PALACE_TO_DOOR = {
    1: "\u4F11\u95E8",
    2: "\u6B7B\u95E8",
    3: "\u4F24\u95E8",
    4: "\u675C\u95E8",
    6: "\u5F00\u95E8",
    7: "\u60CA\u95E8",
    8: "\u751F\u95E8",
    9: "\u666F\u95E8",
    5: "\u6B7B\u95E8"
    // 中五寄坤二→死门
  };
  function resolveZhiFuShi(stem, branch, earthPlate) {
    const xunShou = findXunShou(stem, branch);
    const liuYi = xunShou.liuYi;
    const liuYiPalace = findStemOnEarth(earthPlate, liuYi);
    const effectivePalace = liuYiPalace === 5 ? 2 : liuYiPalace;
    const zhiFuStar = PALACE_TO_STAR[effectivePalace] || "\u5929\u84EC";
    const zhiShiDoor = PALACE_TO_DOOR[effectivePalace] || "\u4F11\u95E8";
    return { zhiFuStar, zhiShiDoor, liuYiPalace, liuYi };
  }
  var YANG_ORDER = [1, 8, 3, 4, 9, 2, 7, 6];
  var YIN_ORDER = [1, 6, 7, 2, 9, 4, 3, 8];
  function getTraversalOrder(dun) {
    return dun === "yang" ? YANG_ORDER : YIN_ORDER;
  }
  function traverse(startPalace, steps, dun) {
    const order = getTraversalOrder(dun);
    const start = startPalace === 5 ? 2 : startPalace;
    const startIdx = order.indexOf(start);
    if (startIdx === -1) return start;
    const targetIdx = (startIdx + steps) % order.length;
    return order[targetIdx];
  }
  var SAN_QI_LIU_YI = ["\u620A", "\u5DF1", "\u5E9A", "\u8F9B", "\u58EC", "\u7678", "\u4E01", "\u4E19", "\u4E59"];
  function layoutEarthPlate(juNumber, dun) {
    const plate = /* @__PURE__ */ new Map();
    const step = dun === "yang" ? 1 : -1;
    let palace = juNumber;
    for (let i = 0; i < 9; i++) {
      const stem = SAN_QI_LIU_YI[i];
      plate.set(palace, stem);
      palace = palace + step;
      if (palace > 9) palace = 1;
      if (palace < 1) palace = 9;
    }
    return plate;
  }
  function findStemOnEarth(earthPlate, stem) {
    const entries = Array.from(earthPlate.entries());
    for (let i = 0; i < entries.length; i++) {
      if (entries[i][1] === stem) return entries[i][0];
    }
    return 1;
  }
  var NINE_STARS = ["\u5929\u84EC", "\u5929\u82AE", "\u5929\u51B2", "\u5929\u8F85", "\u5929\u79BD", "\u5929\u5FC3", "\u5929\u67F1", "\u5929\u4EFB", "\u5929\u82F1"];
  var STAR_HOME_PALACE = {
    "\u5929\u84EC": 1,
    "\u5929\u82AE": 2,
    "\u5929\u51B2": 3,
    "\u5929\u8F85": 4,
    "\u5929\u79BD": 5,
    "\u5929\u5FC3": 6,
    "\u5929\u67F1": 7,
    "\u5929\u4EFB": 8,
    "\u5929\u82F1": 9
  };
  var STAR_ELEMENT = {
    "\u5929\u84EC": "\u6C34",
    "\u5929\u82AE": "\u571F",
    "\u5929\u51B2": "\u6728",
    "\u5929\u8F85": "\u6728",
    "\u5929\u79BD": "\u571F",
    "\u5929\u5FC3": "\u91D1",
    "\u5929\u67F1": "\u91D1",
    "\u5929\u4EFB": "\u571F",
    "\u5929\u82F1": "\u706B"
  };
  var STAR_TRAVERSE_ORDER = ["\u5929\u84EC", "\u5929\u4EFB", "\u5929\u51B2", "\u5929\u8F85", "\u5929\u82F1", "\u5929\u82AE", "\u5929\u67F1", "\u5929\u5FC3"];
  function layoutSkyStars(zhiFuStar, flyStem, earthPlate, options) {
    const skyStars = /* @__PURE__ */ new Map();
    const targetPalace = findStemOnEarth(earthPlate, flyStem);
    const finalTarget = !options?.allowCenter && targetPalace === 5 ? 2 : targetPalace;
    skyStars.set(finalTarget, zhiFuStar);
    const zhiFuIdx = STAR_TRAVERSE_ORDER.indexOf(zhiFuStar);
    if (zhiFuIdx === -1) {
      skyStars.set(options?.allowCenter ? 5 : 2, zhiFuStar);
    }
    const order = YANG_ORDER;
    const startIdx = order.indexOf(finalTarget);
    for (let i = 1; i < 8; i++) {
      const starIdx = (zhiFuIdx + i) % STAR_TRAVERSE_ORDER.length;
      const star = STAR_TRAVERSE_ORDER[starIdx];
      const palaceIdx = (startIdx + i) % order.length;
      let palace = order[palaceIdx];
      if (star === "\u5929\u79BD" && !options?.allowCenter) {
        continue;
      }
      skyStars.set(palace, star);
    }
    if (!options?.allowCenter) {
      if (!Array.from(skyStars.values()).includes("\u5929\u79BD")) {
      }
    }
    return skyStars;
  }
  var EIGHT_DOORS = ["\u4F11\u95E8", "\u751F\u95E8", "\u4F24\u95E8", "\u675C\u95E8", "\u666F\u95E8", "\u6B7B\u95E8", "\u60CA\u95E8", "\u5F00\u95E8"];
  var DOOR_HOME_PALACE = {
    "\u4F11\u95E8": 1,
    "\u6B7B\u95E8": 2,
    "\u4F24\u95E8": 3,
    "\u675C\u95E8": 4,
    "\u666F\u95E8": 9,
    "\u5F00\u95E8": 6,
    "\u60CA\u95E8": 7,
    "\u751F\u95E8": 8
  };
  var DOOR_ELEMENT = {
    "\u4F11\u95E8": "\u6C34",
    "\u6B7B\u95E8": "\u571F",
    "\u4F24\u95E8": "\u6728",
    "\u675C\u95E8": "\u6728",
    "\u666F\u95E8": "\u706B",
    "\u5F00\u95E8": "\u91D1",
    "\u60CA\u95E8": "\u91D1",
    "\u751F\u95E8": "\u571F"
  };
  var DOOR_TRAVERSE_ORDER = ["\u4F11\u95E8", "\u751F\u95E8", "\u4F24\u95E8", "\u675C\u95E8", "\u666F\u95E8", "\u6B7B\u95E8", "\u60CA\u95E8", "\u5F00\u95E8"];
  function layoutDoors(zhiShiDoor, flyBranch, dun, options) {
    const doors = /* @__PURE__ */ new Map();
    const targetPalace = BRANCH_TO_PALACE[flyBranch] || 1;
    const finalTarget = !options?.allowCenter && targetPalace === 5 ? 2 : targetPalace;
    doors.set(finalTarget, zhiShiDoor);
    const zhiShiIdx = DOOR_TRAVERSE_ORDER.indexOf(zhiShiDoor);
    const order = getTraversalOrder(dun);
    const startIdx = order.indexOf(finalTarget);
    for (let i = 1; i < 8; i++) {
      const doorIdx = (zhiShiIdx + i) % DOOR_TRAVERSE_ORDER.length;
      const door = DOOR_TRAVERSE_ORDER[doorIdx];
      const palaceIdx = (startIdx + i) % order.length;
      const palace = order[palaceIdx];
      doors.set(palace, door);
    }
    return doors;
  }
  var EIGHT_GODS = ["\u503C\u7B26", "\u87A3\u86C7", "\u592A\u9634", "\u516D\u5408", "\u767D\u864E", "\u7384\u6B66", "\u4E5D\u5730", "\u4E5D\u5929"];
  var GOD_SHORT_NAME = {
    "\u503C\u7B26": "\u7B26",
    "\u87A3\u86C7": "\u86C7",
    "\u592A\u9634": "\u9634",
    "\u516D\u5408": "\u5408",
    "\u767D\u864E": "\u864E",
    "\u7384\u6B66": "\u7384",
    "\u4E5D\u5730": "\u5730",
    "\u4E5D\u5929": "\u5929"
  };
  function layoutGods(zhiFuPalace, dun) {
    const gods = /* @__PURE__ */ new Map();
    const palace = zhiFuPalace === 5 ? 2 : zhiFuPalace;
    const godOrder = dun === "yang" ? ["\u503C\u7B26", "\u87A3\u86C7", "\u592A\u9634", "\u516D\u5408", "\u767D\u864E", "\u7384\u6B66", "\u4E5D\u5730", "\u4E5D\u5929"] : ["\u503C\u7B26", "\u4E5D\u5929", "\u4E5D\u5730", "\u7384\u6B66", "\u767D\u864E", "\u516D\u5408", "\u592A\u9634", "\u87A3\u86C7"];
    const order = getTraversalOrder(dun);
    const startIdx = order.indexOf(palace);
    for (let i = 0; i < 8; i++) {
      const palaceIdx = (startIdx + i) % order.length;
      const p = order[palaceIdx];
      gods.set(p, godOrder[i]);
    }
    return gods;
  }
  function layoutDiGods(earthPlate, xunYi, dun) {
    const diGods = /* @__PURE__ */ new Map();
    const DI_RING = [6, 1, 8, 3, 4, 9, 2, 7];
    const DI_GOD_YANG = ["\u503C\u7B26", "\u87A3\u86C7", "\u592A\u9634", "\u516D\u5408", "\u767D\u864E", "\u7384\u6B66", "\u4E5D\u5730", "\u4E5D\u5929"];
    const DI_GOD_YIN = ["\u503C\u7B26", "\u4E5D\u5929", "\u4E5D\u5730", "\u7384\u6B66", "\u767D\u864E", "\u516D\u5408", "\u592A\u9634", "\u87A3\u86C7"];
    const godSeq = dun === "yang" ? DI_GOD_YANG : DI_GOD_YIN;
    let startPalace = findStemOnEarth(earthPlate, xunYi);
    if (startPalace === 5) startPalace = 2;
    const startIdx = DI_RING.indexOf(startPalace);
    if (startIdx === -1) return diGods;
    for (let i = 0; i < 8; i++) {
      const palaceIdx = (startIdx + i) % 8;
      const p = DI_RING[palaceIdx];
      diGods.set(p, godSeq[i]);
    }
    return diGods;
  }
  var BRANCH_TO_PALACE = {
    "\u5B50": 1,
    "\u4E11": 8,
    "\u5BC5": 8,
    "\u536F": 3,
    "\u8FB0": 4,
    "\u5DF3": 4,
    "\u5348": 9,
    "\u672A": 2,
    "\u7533": 2,
    "\u9149": 7,
    "\u620C": 6,
    "\u4EA5": 6
  };
  var PALACE_NAMES = {
    1: "\u574E",
    2: "\u5764",
    3: "\u9707",
    4: "\u5DFD",
    5: "\u4E2D",
    6: "\u4E7E",
    7: "\u5151",
    8: "\u826E",
    9: "\u79BB"
  };
  var PALACE_ELEMENTS = {
    1: "\u6C34",
    2: "\u571F",
    3: "\u6728",
    4: "\u6728",
    5: "\u571F",
    6: "\u91D1",
    7: "\u91D1",
    8: "\u571F",
    9: "\u706B"
  };
  var STEM_ELEMENT = {
    "\u7532": "\u6728",
    "\u4E59": "\u6728",
    "\u4E19": "\u706B",
    "\u4E01": "\u706B",
    "\u620A": "\u571F",
    "\u5DF1": "\u571F",
    "\u5E9A": "\u91D1",
    "\u8F9B": "\u91D1",
    "\u58EC": "\u6C34",
    "\u7678": "\u6C34"
  };
  var GRAVE_PALACE = {
    "\u706B": [6],
    "\u6C34": [4],
    "\u91D1": [8],
    "\u6728": [2],
    "\u571F": [4]
  };
  function wxRestricts(a, b) {
    const table = {
      "\u91D1": "\u6728",
      "\u6728": "\u571F",
      "\u571F": "\u6C34",
      "\u6C34": "\u706B",
      "\u706B": "\u91D1"
    };
    return table[a] === b;
  }
  function getKongWang(stem, branch) {
    const si = STEMS.indexOf(stem);
    const bi = BRANCHES.indexOf(branch);
    if (si === -1 || bi === -1) return [];
    const xunStartBranch = (bi - si + 12) % 12;
    const kong1 = BRANCHES[(xunStartBranch + 10) % 12];
    const kong2 = BRANCHES[(xunStartBranch + 11) % 12];
    return [kong1, kong2];
  }
  function assemblePalaces(earthPlate, skyStars, doors, gods, kongWangBranches, hourStem, earthPlateForHourCheck, diGods, customHiddenStems) {
    const palaces = [];
    const PALACE_BRANCHES3 = {
      1: ["\u5B50"],
      2: ["\u672A", "\u7533"],
      3: ["\u536F"],
      4: ["\u8FB0", "\u5DF3"],
      5: [],
      6: ["\u620C", "\u4EA5"],
      7: ["\u9149"],
      8: ["\u4E11", "\u5BC5"],
      9: ["\u5348"]
    };
    const LIU_YI_TO_JIA = {
      "\u620A": "\u7532\u5B50",
      "\u5DF1": "\u7532\u620C",
      "\u5E9A": "\u7532\u7533",
      "\u8F9B": "\u7532\u5348",
      "\u58EC": "\u7532\u8FB0",
      "\u7678": "\u7532\u5BC5"
    };
    for (let num = 1; num <= 9; num++) {
      const actualEarthStem = earthPlate.get(num) || "";
      const actualSkyStem = num !== 5 ? getSkyPlateStems(skyStars, earthPlate, num) : earthPlate.get(5) || earthPlate.get(2) || "";
      const star = skyStars.get(num) || (num === 5 ? "\u5929\u79BD" : "");
      const door = doors.get(num) || "";
      const god = gods.get(num) || "";
      const earthStem = actualSkyStem;
      const skyStem = actualEarthStem;
      const hiddenStems = customHiddenStems?.get(num) || (() => {
        const hs = [];
        const jiaFromSky = LIU_YI_TO_JIA[actualSkyStem];
        const jiaFromEarth = LIU_YI_TO_JIA[actualEarthStem];
        if (jiaFromEarth) {
          hs.push(jiaFromEarth);
        } else if (jiaFromSky) {
          hs.push(jiaFromSky);
        }
        return hs;
      })();
      const marks = [];
      const palaceBranches = PALACE_BRANCHES3[num] || [];
      if (palaceBranches.some((b) => kongWangBranches.includes(b))) {
        marks.push("\u65F6\u7A7A");
      }
      const doorElem = DOOR_ELEMENT[door];
      const palaceElem = PALACE_ELEMENTS[num];
      if (doorElem && palaceElem && doorElem !== palaceElem && wxRestricts(doorElem, palaceElem)) {
        marks.push("\u8FEB");
      }
      const tianPanGan = earthStem;
      if (tianPanGan === "\u620A" && num === 3 || tianPanGan === "\u5DF1" && num === 2 || tianPanGan === "\u5E9A" && num === 8 || tianPanGan === "\u8F9B" && num === 9 || tianPanGan === "\u58EC" && num === 4 || tianPanGan === "\u7678" && num === 4) {
        marks.push("\u5211");
      }
      let hasMu = false;
      const stemElem = STEM_ELEMENT[tianPanGan];
      if (stemElem && GRAVE_PALACE[stemElem]?.includes(num)) {
        marks.push("\u5893");
        hasMu = true;
      }
      const STEM_GRAVE = {
        "\u7532": 2,
        "\u4E59": 6,
        "\u4E19": 6,
        "\u4E01": 8,
        "\u620A": 6,
        "\u5DF1": 8,
        "\u5E9A": 8,
        "\u8F9B": 4,
        "\u58EC": 4,
        "\u7678": 2
      };
      if (!hasMu && STEM_GRAVE[tianPanGan] === num) {
        marks.push("\u5893");
      }
      let jiGongTarget = 0;
      for (const [p, s] of skyStars.entries()) {
        if (s === "\u5929\u82AE" && p !== 5) {
          jiGongTarget = p;
          break;
        }
      }
      const jiStemVal = earthPlate.get(5) || "";
      const jiStem = jiGongTarget && num === jiGongTarget && num !== 5 ? jiStemVal : "";
      const jiMarks = [];
      if (jiStem) {
        if (jiStem === "\u620A" && num === 3 || jiStem === "\u5DF1" && num === 2 || jiStem === "\u5E9A" && num === 8 || jiStem === "\u8F9B" && num === 9 || jiStem === "\u58EC" && num === 4 || jiStem === "\u7678" && num === 4) {
          jiMarks.push("\u5211");
        }
        const jiWx = STEM_ELEMENT[jiStem];
        if (jiWx && GRAVE_PALACE[jiWx]?.includes(num)) {
          jiMarks.push("\u5893");
        } else if (STEM_GRAVE[jiStem] === num) {
          jiMarks.push("\u5893");
        }
      }
      palaces.push({
        palaceNumber: num,
        palaceName: PALACE_NAMES[num] || "",
        palaceElement: PALACE_ELEMENTS[num] || "",
        skyStem,
        earthStem,
        hiddenStems,
        star,
        starElement: STAR_ELEMENT[star] || "",
        door,
        doorElement: DOOR_ELEMENT[door] || "",
        god,
        godShort: GOD_SHORT_NAME[god] || "",
        marks,
        jiMarks: jiMarks.length > 0 ? jiMarks : void 0,
        diGod: diGods ? GOD_SHORT_NAME[diGods.get(num) || ""] || "" : void 0
      });
    }
    return palaces;
  }
  function getSkyPlateStems(skyStars, earthPlate, palaceNum) {
    const starInPalace = skyStars.get(palaceNum);
    if (!starInPalace) return earthPlate.get(palaceNum) || "";
    const starHome = STAR_HOME_PALACE[starInPalace];
    if (!starHome) return earthPlate.get(palaceNum) || "";
    const homePalace = starHome === 5 ? earthPlate.has(5) ? 5 : 2 : starHome;
    return earthPlate.get(homePalace) || "";
  }
  function getBranchCategory(branch) {
    const si_meng = ["\u5BC5", "\u7533", "\u5DF3", "\u4EA5"];
    const si_zhong = ["\u5B50", "\u5348", "\u536F", "\u9149"];
    if (si_meng.includes(branch)) return "upper";
    if (si_zhong.includes(branch)) return "middle";
    return "lower";
  }

  // src/engines/nianjia.ts
  function getNianJiaJu(year) {
    const offset = ((year - 1864) % 180 + 180) % 180;
    if (offset < 60) return { yuan: "\u4E0A", juNumber: 1 };
    if (offset < 120) return { yuan: "\u4E2D", juNumber: 4 };
    return { yuan: "\u4E0B", juNumber: 7 };
  }
  function getYearGanZhi(year) {
    const idx = ((year - 4) % 60 + 60) % 60;
    const stemIdx = idx % 10;
    const branchIdx = idx % 12;
    return {
      stem: STEMS[stemIdx],
      branch: BRANCHES[branchIdx],
      stemIdx,
      branchIdx
    };
  }
  function nianJiaGenerate(year) {
    const YANG_ORDER4 = [1, 8, 3, 4, 9, 2, 7, 6];
    const { yuan, juNumber } = getNianJiaJu(year);
    const earthPlate = layoutEarthPlate(juNumber, "yin");
    const yearGz = getYearGanZhi(year);
    const yearXunShou = findXunShou(yearGz.stem, yearGz.branch);
    const { zhiFuStar, zhiShiDoor, liuYiPalace } = resolveZhiFuShi(yearGz.stem, yearGz.branch, earthPlate);
    const yearStemForFind = yearGz.stem === "\u7532" ? yearXunShou.liuYi : yearGz.stem;
    const skyStars = layoutSkyStars(zhiFuStar, yearStemForFind, earthPlate);
    const xunShouBranch = yearXunShou.xunShou.charAt(1);
    const xunBranchIdx = BRANCHES.indexOf(xunShouBranch);
    const yearBranchIdx = BRANCHES.indexOf(yearGz.branch);
    const branchSteps = ((yearBranchIdx - xunBranchIdx) % 12 + 12) % 12;
    let zhiShiStartPalace = liuYiPalace;
    let zhiShiLandPalace = zhiShiStartPalace;
    for (let s = 0; s < branchSteps; s++) {
      zhiShiLandPalace--;
      if (zhiShiLandPalace < 1) zhiShiLandPalace = 9;
    }
    const zhiShiFinalPalace = zhiShiLandPalace === 5 ? 2 : zhiShiLandPalace;
    const DOOR_ORDER3 = ["\u4F11\u95E8", "\u751F\u95E8", "\u4F24\u95E8", "\u675C\u95E8", "\u666F\u95E8", "\u6B7B\u95E8", "\u60CA\u95E8", "\u5F00\u95E8"];
    const zhiShiIdx = DOOR_ORDER3.indexOf(zhiShiDoor);
    const doors = /* @__PURE__ */ new Map();
    const yangStartIdx = YANG_ORDER4.indexOf(zhiShiFinalPalace);
    for (let i = 0; i < 8; i++) {
      const doorIdx = (zhiShiIdx + i) % 8;
      const door = DOOR_ORDER3[doorIdx];
      const palaceIdx = (yangStartIdx + i) % 8;
      const palace = YANG_ORDER4[palaceIdx];
      doors.set(palace, door);
    }
    const zhiFuPalace = findStemOnEarth(earthPlate, yearStemForFind);
    const zhiFuEffective = zhiFuPalace === 5 ? 2 : zhiFuPalace;
    const GOD_ORDER_YIN3 = ["\u503C\u7B26", "\u4E5D\u5929", "\u4E5D\u5730", "\u7384\u6B66", "\u767D\u864E", "\u516D\u5408", "\u592A\u9634", "\u87A3\u86C7"];
    const gods = /* @__PURE__ */ new Map();
    const godStartIdx = YANG_ORDER4.indexOf(zhiFuEffective);
    for (let i = 0; i < 8; i++) {
      const palaceIdx = (godStartIdx + i) % 8;
      const palace = YANG_ORDER4[palaceIdx];
      gods.set(palace, GOD_ORDER_YIN3[i]);
    }
    const kongWang = getKongWang(yearGz.stem, yearGz.branch);
    const diGods = layoutDiGods(earthPlate, yearXunShou.liuYi, "yin");
    const DOOR_HOME_PALACE4 = {
      "\u4F11\u95E8": 1,
      "\u751F\u95E8": 8,
      "\u4F24\u95E8": 3,
      "\u675C\u95E8": 4,
      "\u666F\u95E8": 9,
      "\u6B7B\u95E8": 2,
      "\u60CA\u95E8": 7,
      "\u5F00\u95E8": 6
    };
    const doorHomePalace = DOOR_HOME_PALACE4[zhiShiDoor] || 1;
    const doorCurrentPalace = zhiShiFinalPalace;
    const doorHomeIdx = YANG_ORDER4.indexOf(doorHomePalace);
    const doorCurrentIdx = YANG_ORDER4.indexOf(doorCurrentPalace);
    const gearSteps = ((doorCurrentIdx - doorHomeIdx) % 8 + 8) % 8;
    const xunShouStemIdx = STEMS.indexOf(yearXunShou.xunShou.charAt(0));
    const xunShouBranchIdx2 = BRANCHES.indexOf(yearXunShou.xunShou.charAt(1));
    const branchOffset = ((xunShouBranchIdx2 - xunShouStemIdx) % 12 + 12) % 12;
    const customHiddenStems = /* @__PURE__ */ new Map();
    for (let num = 1; num <= 9; num++) {
      if (num === 5) {
        const stem5 = earthPlate.get(5);
        if (stem5) {
          const stemIdx5 = STEMS.indexOf(stem5);
          const branchIdx5 = (stemIdx5 + branchOffset) % 12;
          customHiddenStems.set(5, [stem5 + BRANCHES[branchIdx5]]);
        }
        continue;
      }
      const palaceRingIdx = YANG_ORDER4.indexOf(num);
      if (palaceRingIdx === -1) continue;
      const sourceRingIdx = ((palaceRingIdx - gearSteps) % 8 + 8) % 8;
      const sourcePalace = YANG_ORDER4[sourceRingIdx];
      const hiddenStem = earthPlate.get(sourcePalace) || "";
      if (!hiddenStem) continue;
      const stemIdx = STEMS.indexOf(hiddenStem);
      const matchBranchIdx = (stemIdx + branchOffset) % 12;
      customHiddenStems.set(num, [hiddenStem + BRANCHES[matchBranchIdx]]);
    }
    const YI_MA_MAP2 = {
      "\u7533": "\u5BC5",
      "\u5B50": "\u5BC5",
      "\u8FB0": "\u5BC5",
      "\u5DF3": "\u4EA5",
      "\u9149": "\u4EA5",
      "\u4E11": "\u4EA5",
      "\u5BC5": "\u7533",
      "\u5348": "\u7533",
      "\u620C": "\u7533",
      "\u4EA5": "\u5DF3",
      "\u536F": "\u5DF3",
      "\u672A": "\u5DF3"
    };
    const BRANCH_TO_PALACE3 = {
      "\u5B50": 1,
      "\u4E11": 8,
      "\u5BC5": 8,
      "\u536F": 3,
      "\u8FB0": 4,
      "\u5DF3": 4,
      "\u5348": 9,
      "\u672A": 2,
      "\u7533": 2,
      "\u9149": 7,
      "\u620C": 6,
      "\u4EA5": 6
    };
    const yiMaBranch = YI_MA_MAP2[yearGz.branch] || "";
    const postHorsePalace = yiMaBranch ? BRANCH_TO_PALACE3[yiMaBranch] || 0 : 0;
    const jiGanStemValue = earthPlate.get(5) || "";
    const PALACE_ORIGINAL_STAR3 = {
      1: "\u5929\u84EC",
      2: "\u5929\u82AE",
      3: "\u5929\u51B2",
      4: "\u5929\u8F85",
      5: "\u5929\u79BD",
      6: "\u5929\u5FC3",
      7: "\u5929\u67F1",
      8: "\u5929\u4EFB",
      9: "\u5929\u82F1"
    };
    let jiGongTargetPalace = 0;
    for (const [palace, star] of skyStars.entries()) {
      if (star === "\u5929\u82AE" && palace !== 5) {
        jiGongTargetPalace = palace;
        break;
      }
    }
    const tianYiStar = PALACE_ORIGINAL_STAR3[zhiFuEffective] || "";
    let tianYiPalace = 0;
    for (const [palace, star] of skyStars.entries()) {
      if (star === tianYiStar && palace !== 5) {
        tianYiPalace = palace;
        break;
      }
    }
    const palaces = assemblePalaces(earthPlate, skyStars, doors, gods, kongWang, void 0, void 0, diGods, customHiddenStems);
    for (const p of palaces) {
      if (p.palaceNumber === postHorsePalace) {
        p.marks.push("\u9A6C");
      }
      if (jiGongTargetPalace && p.palaceNumber === jiGongTargetPalace && p.palaceNumber !== 5) {
        p.jiGanStem = jiGanStemValue;
      }
    }
    const STEM_COLORS2 = {
      "\u7532": "#228B22",
      "\u4E59": "#228B22",
      // 木=绿
      "\u4E19": "#DC143C",
      "\u4E01": "#DC143C",
      // 火=红
      "\u620A": "#DAA520",
      "\u5DF1": "#DAA520",
      // 土=黄
      "\u5E9A": "#B8860B",
      "\u8F9B": "#B8860B",
      // 金=金
      "\u58EC": "#4169E1",
      "\u7678": "#4169E1"
      // 水=蓝
    };
    return {
      palaces,
      zhiFuStar,
      zhiShiDoor,
      zhiFuPalace: zhiFuEffective,
      zhiShiPalace: zhiShiFinalPalace,
      dun: "yin",
      juNumber,
      yuan,
      type: "nianjia",
      kongWang,
      tianYiStar,
      tianYiPalace,
      jiGongArrow: jiGongTargetPalace ? {
        palace: jiGongTargetPalace,
        color: STEM_COLORS2[jiGanStemValue] || "#DAA520"
      } : void 0,
      fourPillars: {
        year: { gan: yearGz.stem, zhi: yearGz.branch },
        month: { gan: "", zhi: "" },
        day: { gan: "", zhi: "" },
        hour: { gan: "", zhi: "" }
      }
    };
  }

  // src/engines/yuejia.ts
  var YANG_ORDER2 = [1, 8, 3, 4, 9, 2, 7, 6];
  var DOOR_ORDER = ["\u4F11\u95E8", "\u751F\u95E8", "\u4F24\u95E8", "\u675C\u95E8", "\u666F\u95E8", "\u6B7B\u95E8", "\u60CA\u95E8", "\u5F00\u95E8"];
  var GOD_ORDER_YIN = ["\u503C\u7B26", "\u4E5D\u5929", "\u4E5D\u5730", "\u7384\u6B66", "\u767D\u864E", "\u516D\u5408", "\u592A\u9634", "\u87A3\u86C7"];
  var DOOR_HOME_PALACE2 = {
    "\u4F11\u95E8": 1,
    "\u751F\u95E8": 8,
    "\u4F24\u95E8": 3,
    "\u675C\u95E8": 4,
    "\u666F\u95E8": 9,
    "\u6B7B\u95E8": 2,
    "\u60CA\u95E8": 7,
    "\u5F00\u95E8": 6
  };
  var PALACE_ORIGINAL_STAR = {
    1: "\u5929\u84EC",
    2: "\u5929\u82AE",
    3: "\u5929\u51B2",
    4: "\u5929\u8F85",
    5: "\u5929\u79BD",
    6: "\u5929\u5FC3",
    7: "\u5929\u67F1",
    8: "\u5929\u4EFB",
    9: "\u5929\u82F1"
  };
  function getYueJiaJu(year) {
    const gzIdx = ((year - 4) % 60 + 60) % 60;
    const block = Math.floor(gzIdx / 5);
    let ju = (7 + block * 3) % 9;
    if (ju === 0) ju = 9;
    const yuanMap = { 7: "\u4E0B", 1: "\u4E0A", 4: "\u4E2D" };
    return { yuan: yuanMap[ju] || "\u4E0B", juNumber: ju };
  }
  function getMonthGanZhi(year, month, yearStem) {
    const monthBranchIdx = (month + 1) % 12;
    const branch = BRANCHES[monthBranchIdx];
    const yearStemIdx = STEMS.indexOf(yearStem);
    const startStemIdx = [2, 4, 6, 8, 0][yearStemIdx % 5];
    const stemIdx = (startStemIdx + (month - 1)) % 10;
    const stem = STEMS[stemIdx];
    return { stem, branch };
  }
  function yueJiaGenerate(year, month) {
    const yearGzIdx = ((year - 4) % 60 + 60) % 60;
    const yearStem = STEMS[yearGzIdx % 10];
    const yearBranch = BRANCHES[yearGzIdx % 12];
    const { yuan, juNumber } = getYueJiaJu(year);
    const earthPlate = layoutEarthPlate(juNumber, "yin");
    const monthGz = getMonthGanZhi(year, month, yearStem);
    const monthXunShou = findXunShou(monthGz.stem, monthGz.branch);
    const { zhiFuStar, zhiShiDoor, liuYiPalace } = resolveZhiFuShi(monthGz.stem, monthGz.branch, earthPlate);
    const monthStemForFind = monthGz.stem === "\u7532" ? monthXunShou.liuYi : monthGz.stem;
    const skyStars = layoutSkyStars(zhiFuStar, monthStemForFind, earthPlate);
    const xunShouBranch = monthXunShou.xunShou.charAt(1);
    const xunBranchIdx = BRANCHES.indexOf(xunShouBranch);
    const monthBranchIdx = BRANCHES.indexOf(monthGz.branch);
    const branchSteps = ((monthBranchIdx - xunBranchIdx) % 12 + 12) % 12;
    const doorHome = DOOR_HOME_PALACE2[zhiShiDoor] || 1;
    let zhiShiLandPalace = liuYiPalace;
    for (let s = 0; s < branchSteps; s++) {
      zhiShiLandPalace--;
      if (zhiShiLandPalace < 1) zhiShiLandPalace = 9;
    }
    const zhiShiFinalPalace = zhiShiLandPalace === 5 ? 2 : zhiShiLandPalace;
    const zhiShiIdx = DOOR_ORDER.indexOf(zhiShiDoor);
    const doors = /* @__PURE__ */ new Map();
    const yangDoorStart = YANG_ORDER2.indexOf(zhiShiFinalPalace);
    for (let i = 0; i < 8; i++) {
      const doorIdx = (zhiShiIdx + i) % 8;
      const door = DOOR_ORDER[doorIdx];
      const palaceIdx = (yangDoorStart + i) % 8;
      const palace = YANG_ORDER2[palaceIdx];
      doors.set(palace, door);
    }
    const zhiFuPalace = findStemOnEarth(earthPlate, monthStemForFind);
    const zhiFuEffective = zhiFuPalace === 5 ? 2 : zhiFuPalace;
    const gods = /* @__PURE__ */ new Map();
    const godStartIdx = YANG_ORDER2.indexOf(zhiFuEffective);
    for (let i = 0; i < 8; i++) {
      const palaceIdx = (godStartIdx + i) % 8;
      const palace = YANG_ORDER2[palaceIdx];
      gods.set(palace, GOD_ORDER_YIN[i]);
    }
    const kongWang = getKongWang(monthGz.stem, monthGz.branch);
    const diGods = layoutDiGods(earthPlate, monthXunShou.liuYi, "yin");
    const doorCurrentPalace = zhiShiFinalPalace;
    const doorHomeIdx = YANG_ORDER2.indexOf(doorHome);
    const doorCurrentIdx = YANG_ORDER2.indexOf(doorCurrentPalace);
    const gearSteps = ((doorCurrentIdx - doorHomeIdx) % 8 + 8) % 8;
    const xunShouStemIdx = STEMS.indexOf(monthXunShou.xunShou.charAt(0));
    const xunShouBranchIdx2 = BRANCHES.indexOf(monthXunShou.xunShou.charAt(1));
    const branchOffset = ((xunShouBranchIdx2 - xunShouStemIdx) % 12 + 12) % 12;
    const customHiddenStems = /* @__PURE__ */ new Map();
    for (let num = 1; num <= 9; num++) {
      if (num === 5) {
        const stem5 = earthPlate.get(5);
        if (stem5) {
          const stemIdx5 = STEMS.indexOf(stem5);
          const branchIdx5 = (stemIdx5 + branchOffset) % 12;
          customHiddenStems.set(5, [stem5 + BRANCHES[branchIdx5]]);
        }
        continue;
      }
      const palaceRingIdx = YANG_ORDER2.indexOf(num);
      if (palaceRingIdx === -1) continue;
      const sourceRingIdx = ((palaceRingIdx - gearSteps) % 8 + 8) % 8;
      const sourcePalace = YANG_ORDER2[sourceRingIdx];
      const hiddenStem = earthPlate.get(sourcePalace) || "";
      if (!hiddenStem) continue;
      const stemIdx = STEMS.indexOf(hiddenStem);
      const matchBranchIdx = (stemIdx + branchOffset) % 12;
      customHiddenStems.set(num, [hiddenStem + BRANCHES[matchBranchIdx]]);
    }
    const YI_MA_MAP2 = {
      "\u7533": "\u5BC5",
      "\u5B50": "\u5BC5",
      "\u8FB0": "\u5BC5",
      "\u5DF3": "\u4EA5",
      "\u9149": "\u4EA5",
      "\u4E11": "\u4EA5",
      "\u5BC5": "\u7533",
      "\u5348": "\u7533",
      "\u620C": "\u7533",
      "\u4EA5": "\u5DF3",
      "\u536F": "\u5DF3",
      "\u672A": "\u5DF3"
    };
    const BRANCH_TO_PALACE3 = {
      "\u5B50": 1,
      "\u4E11": 8,
      "\u5BC5": 8,
      "\u536F": 3,
      "\u8FB0": 4,
      "\u5DF3": 4,
      "\u5348": 9,
      "\u672A": 2,
      "\u7533": 2,
      "\u9149": 7,
      "\u620C": 6,
      "\u4EA5": 6
    };
    const yiMaBranch = YI_MA_MAP2[monthGz.branch] || "";
    const postHorsePalace = yiMaBranch ? BRANCH_TO_PALACE3[yiMaBranch] || 0 : 0;
    const jiGanStemValue = earthPlate.get(5) || "";
    let jiGongTargetPalace = 0;
    for (const [palace, star] of skyStars.entries()) {
      if (star === "\u5929\u82AE" && palace !== 5) {
        jiGongTargetPalace = palace;
        break;
      }
    }
    const tianYiStar = PALACE_ORIGINAL_STAR[zhiFuEffective] || "";
    let tianYiPalace = 0;
    for (const [palace, star] of skyStars.entries()) {
      if (star === tianYiStar && palace !== 5) {
        tianYiPalace = palace;
        break;
      }
    }
    const palaces = assemblePalaces(earthPlate, skyStars, doors, gods, kongWang, void 0, void 0, diGods, customHiddenStems);
    for (const p of palaces) {
      if (p.palaceNumber === postHorsePalace) {
        p.marks.push("\u9A6C");
      }
      if (jiGongTargetPalace && p.palaceNumber === jiGongTargetPalace && p.palaceNumber !== 5) {
        p.jiGanStem = jiGanStemValue;
      }
    }
    const STEM_COLORS2 = {
      "\u7532": "#228B22",
      "\u4E59": "#228B22",
      "\u4E19": "#DC143C",
      "\u4E01": "#DC143C",
      "\u620A": "#DAA520",
      "\u5DF1": "#DAA520",
      "\u5E9A": "#B8860B",
      "\u8F9B": "#B8860B",
      "\u58EC": "#4169E1",
      "\u7678": "#4169E1"
    };
    return {
      palaces,
      zhiFuStar,
      zhiShiDoor,
      zhiFuPalace: zhiFuEffective,
      zhiShiPalace: zhiShiFinalPalace,
      dun: "yin",
      juNumber,
      yuan,
      type: "yuejia",
      kongWang,
      tianYiStar,
      tianYiPalace,
      jiGongArrow: jiGongTargetPalace ? {
        palace: jiGongTargetPalace,
        color: STEM_COLORS2[jiGanStemValue] || "#DAA520"
      } : void 0,
      fourPillars: {
        year: { gan: yearStem, zhi: yearBranch },
        month: { gan: monthGz.stem, zhi: monthGz.branch },
        day: { gan: "", zhi: "" },
        hour: { gan: "", zhi: "" }
      }
    };
  }

  // node_modules/lunar-typescript/dist/index.mjs
  var _SolarUtil = class {
    static isLeapYear(year) {
      if (year < 1600) {
        return year % 4 === 0;
      }
      return year % 4 === 0 && year % 100 !== 0 || year % 400 === 0;
    }
    static getDaysOfMonth(year, month) {
      if (1582 === year && 10 === month) {
        return 21;
      }
      const m = month - 1;
      let d = _SolarUtil.DAYS_OF_MONTH[m];
      if (m === 1 && _SolarUtil.isLeapYear(year)) {
        d++;
      }
      return d;
    }
    static getDaysOfYear(year) {
      if (1582 === year) {
        return 355;
      }
      return _SolarUtil.isLeapYear(year) ? 366 : 365;
    }
    static getDaysInYear(year, month, day) {
      let days = 0;
      for (let i = 1; i < month; i++) {
        days += _SolarUtil.getDaysOfMonth(year, i);
      }
      let d = day;
      if (1582 === year && 10 === month && day >= 15) {
        if (day >= 15) {
          d -= 10;
        } else if (day > 4) {
          throw new Error(`wrong solar year ${year} month ${month} day ${day}`);
        }
      }
      days += d;
      return days;
    }
    static getWeeksOfMonth(year, month, start) {
      return Math.ceil((_SolarUtil.getDaysOfMonth(year, month) + Solar.fromYmd(year, month, 1).getWeek() - start) / 7);
    }
    static getDaysBetween(ay, am, ad, by, bm, bd) {
      if (ay == by) {
        return _SolarUtil.getDaysInYear(by, bm, bd) - _SolarUtil.getDaysInYear(ay, am, ad);
      } else if (ay > by) {
        let days = _SolarUtil.getDaysOfYear(by) - _SolarUtil.getDaysInYear(by, bm, bd);
        for (let i = by + 1; i < ay; i++) {
          days += _SolarUtil.getDaysOfYear(i);
        }
        days += _SolarUtil.getDaysInYear(ay, am, ad);
        return -days;
      } else {
        let days = _SolarUtil.getDaysOfYear(ay) - _SolarUtil.getDaysInYear(ay, am, ad);
        for (let i = ay + 1; i < by; i++) {
          days += _SolarUtil.getDaysOfYear(i);
        }
        days += _SolarUtil.getDaysInYear(by, bm, bd);
        return days;
      }
    }
  };
  var SolarUtil = _SolarUtil;
  SolarUtil.WEEK = ["{w.sun}", "{w.mon}", "{w.tues}", "{w.wed}", "{w.thur}", "{w.fri}", "{w.sat}"];
  SolarUtil.DAYS_OF_MONTH = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  SolarUtil.XINGZUO = ["{xz.aries}", "{xz.taurus}", "{xz.gemini}", "{xz.cancer}", "{xz.leo}", "{xz.virgo}", "{xz.libra}", "{xz.scorpio}", "{xz.sagittarius}", "{xz.capricornus}", "{xz.aquarius}", "{xz.pisces}"];
  SolarUtil.FESTIVAL = {
    "1-1": "{jr.yuanDan}",
    "2-14": "{jr.qingRen}",
    "3-8": "{jr.fuNv}",
    "3-12": "{jr.zhiShu}",
    "3-15": "{jr.xiaoFei}",
    "4-1": "{jr.yuRen}",
    "5-1": "{jr.wuYi}",
    "5-4": "{jr.qingNian}",
    "6-1": "{jr.erTong}",
    "7-1": "{jr.jianDang}",
    "8-1": "{jr.jianJun}",
    "9-10": "{jr.jiaoShi}",
    "10-1": "{jr.guoQing}",
    "10-31": "{jr.wanShengYe}",
    "11-1": "{jr.wanSheng}",
    "12-24": "{jr.pingAn}",
    "12-25": "{jr.shengDan}"
  };
  SolarUtil.OTHER_FESTIVAL = {
    "1-8": ["\u5468\u6069\u6765\u901D\u4E16\u7EAA\u5FF5\u65E5"],
    "1-10": ["\u4E2D\u56FD\u4EBA\u6C11\u8B66\u5BDF\u8282"],
    "1-14": ["\u65E5\u8BB0\u60C5\u4EBA\u8282"],
    "1-21": ["\u5217\u5B81\u901D\u4E16\u7EAA\u5FF5\u65E5"],
    "1-26": ["\u56FD\u9645\u6D77\u5173\u65E5"],
    "1-27": ["\u56FD\u9645\u5927\u5C60\u6740\u7EAA\u5FF5\u65E5"],
    "2-2": ["\u4E16\u754C\u6E7F\u5730\u65E5"],
    "2-4": ["\u4E16\u754C\u6297\u764C\u65E5"],
    "2-7": ["\u4EAC\u6C49\u94C1\u8DEF\u7F62\u5DE5\u7EAA\u5FF5\u65E5"],
    "2-10": ["\u56FD\u9645\u6C14\u8C61\u8282"],
    "2-19": ["\u9093\u5C0F\u5E73\u901D\u4E16\u7EAA\u5FF5\u65E5"],
    "2-20": ["\u4E16\u754C\u793E\u4F1A\u516C\u6B63\u65E5"],
    "2-21": ["\u56FD\u9645\u6BCD\u8BED\u65E5"],
    "2-24": ["\u7B2C\u4E09\u4E16\u754C\u9752\u5E74\u65E5"],
    "3-1": ["\u56FD\u9645\u6D77\u8C79\u65E5"],
    "3-3": ["\u4E16\u754C\u91CE\u751F\u52A8\u690D\u7269\u65E5", "\u5168\u56FD\u7231\u8033\u65E5"],
    "3-5": ["\u5468\u6069\u6765\u8BDE\u8FB0\u7EAA\u5FF5\u65E5", "\u4E2D\u56FD\u9752\u5E74\u5FD7\u613F\u8005\u670D\u52A1\u65E5"],
    "3-6": ["\u4E16\u754C\u9752\u5149\u773C\u65E5"],
    "3-7": ["\u5973\u751F\u8282"],
    "3-12": ["\u5B59\u4E2D\u5C71\u901D\u4E16\u7EAA\u5FF5\u65E5"],
    "3-14": ["\u9A6C\u514B\u601D\u901D\u4E16\u7EAA\u5FF5\u65E5", "\u767D\u8272\u60C5\u4EBA\u8282"],
    "3-17": ["\u56FD\u9645\u822A\u6D77\u65E5"],
    "3-18": ["\u5168\u56FD\u79D1\u6280\u4EBA\u624D\u6D3B\u52A8\u65E5", "\u5168\u56FD\u7231\u809D\u65E5"],
    "3-20": ["\u56FD\u9645\u5E78\u798F\u65E5"],
    "3-21": ["\u4E16\u754C\u68EE\u6797\u65E5", "\u4E16\u754C\u7761\u7720\u65E5", "\u56FD\u9645\u6D88\u9664\u79CD\u65CF\u6B67\u89C6\u65E5"],
    "3-22": ["\u4E16\u754C\u6C34\u65E5"],
    "3-23": ["\u4E16\u754C\u6C14\u8C61\u65E5"],
    "3-24": ["\u4E16\u754C\u9632\u6CBB\u7ED3\u6838\u75C5\u65E5"],
    "3-29": ["\u4E2D\u56FD\u9EC4\u82B1\u5C97\u4E03\u5341\u4E8C\u70C8\u58EB\u6B89\u96BE\u7EAA\u5FF5\u65E5"],
    "4-2": ["\u56FD\u9645\u513F\u7AE5\u56FE\u4E66\u65E5", "\u4E16\u754C\u81EA\u95ED\u75C7\u65E5"],
    "4-4": ["\u56FD\u9645\u5730\u96F7\u884C\u52A8\u65E5"],
    "4-7": ["\u4E16\u754C\u536B\u751F\u65E5"],
    "4-8": ["\u56FD\u9645\u73CD\u7A00\u52A8\u7269\u4FDD\u62A4\u65E5"],
    "4-12": ["\u4E16\u754C\u822A\u5929\u65E5"],
    "4-14": ["\u9ED1\u8272\u60C5\u4EBA\u8282"],
    "4-15": ["\u5168\u6C11\u56FD\u5BB6\u5B89\u5168\u6559\u80B2\u65E5"],
    "4-22": ["\u4E16\u754C\u5730\u7403\u65E5", "\u5217\u5B81\u8BDE\u8FB0\u7EAA\u5FF5\u65E5"],
    "4-23": ["\u4E16\u754C\u8BFB\u4E66\u65E5"],
    "4-24": ["\u4E2D\u56FD\u822A\u5929\u65E5"],
    "4-25": ["\u513F\u7AE5\u9884\u9632\u63A5\u79CD\u5BA3\u4F20\u65E5"],
    "4-26": ["\u4E16\u754C\u77E5\u8BC6\u4EA7\u6743\u65E5", "\u5168\u56FD\u759F\u75BE\u65E5"],
    "4-28": ["\u4E16\u754C\u5B89\u5168\u751F\u4EA7\u4E0E\u5065\u5EB7\u65E5"],
    "4-30": ["\u5168\u56FD\u4EA4\u901A\u5B89\u5168\u53CD\u601D\u65E5"],
    "5-2": ["\u4E16\u754C\u91D1\u67AA\u9C7C\u65E5"],
    "5-3": ["\u4E16\u754C\u65B0\u95FB\u81EA\u7531\u65E5"],
    "5-5": ["\u9A6C\u514B\u601D\u8BDE\u8FB0\u7EAA\u5FF5\u65E5"],
    "5-8": ["\u4E16\u754C\u7EA2\u5341\u5B57\u65E5"],
    "5-11": ["\u4E16\u754C\u80A5\u80D6\u65E5"],
    "5-12": ["\u5168\u56FD\u9632\u707E\u51CF\u707E\u65E5", "\u62A4\u58EB\u8282"],
    "5-14": ["\u73AB\u7470\u60C5\u4EBA\u8282"],
    "5-15": ["\u56FD\u9645\u5BB6\u5EAD\u65E5"],
    "5-19": ["\u4E2D\u56FD\u65C5\u6E38\u65E5"],
    "5-20": ["\u7F51\u7EDC\u60C5\u4EBA\u8282"],
    "5-22": ["\u56FD\u9645\u751F\u7269\u591A\u6837\u6027\u65E5"],
    "5-25": ["525\u5FC3\u7406\u5065\u5EB7\u8282"],
    "5-27": ["\u4E0A\u6D77\u89E3\u653E\u65E5"],
    "5-29": ["\u56FD\u9645\u7EF4\u548C\u4EBA\u5458\u65E5"],
    "5-30": ["\u4E2D\u56FD\u4E94\u5345\u8FD0\u52A8\u7EAA\u5FF5\u65E5"],
    "5-31": ["\u4E16\u754C\u65E0\u70DF\u65E5"],
    "6-3": ["\u4E16\u754C\u81EA\u884C\u8F66\u65E5"],
    "6-5": ["\u4E16\u754C\u73AF\u5883\u65E5"],
    "6-6": ["\u5168\u56FD\u7231\u773C\u65E5"],
    "6-8": ["\u4E16\u754C\u6D77\u6D0B\u65E5"],
    "6-11": ["\u4E2D\u56FD\u4EBA\u53E3\u65E5"],
    "6-14": ["\u4E16\u754C\u732E\u8840\u65E5", "\u4EB2\u4EB2\u60C5\u4EBA\u8282"],
    "6-17": ["\u4E16\u754C\u9632\u6CBB\u8352\u6F20\u5316\u4E0E\u5E72\u65F1\u65E5"],
    "6-20": ["\u4E16\u754C\u96BE\u6C11\u65E5"],
    "6-21": ["\u56FD\u9645\u745C\u4F3D\u65E5"],
    "6-25": ["\u5168\u56FD\u571F\u5730\u65E5"],
    "6-26": ["\u56FD\u9645\u7981\u6BD2\u65E5", "\u8054\u5408\u56FD\u5BAA\u7AE0\u65E5"],
    "7-1": ["\u9999\u6E2F\u56DE\u5F52\u7EAA\u5FF5\u65E5"],
    "7-6": ["\u56FD\u9645\u63A5\u543B\u65E5", "\u6731\u5FB7\u901D\u4E16\u7EAA\u5FF5\u65E5"],
    "7-7": ["\u4E03\u4E03\u4E8B\u53D8\u7EAA\u5FF5\u65E5"],
    "7-11": ["\u4E16\u754C\u4EBA\u53E3\u65E5", "\u4E2D\u56FD\u822A\u6D77\u65E5"],
    "7-14": ["\u94F6\u8272\u60C5\u4EBA\u8282"],
    "7-18": ["\u66FC\u5FB7\u62C9\u56FD\u9645\u65E5"],
    "7-30": ["\u56FD\u9645\u53CB\u8C0A\u65E5"],
    "8-3": ["\u7537\u4EBA\u8282"],
    "8-5": ["\u6069\u683C\u65AF\u901D\u4E16\u7EAA\u5FF5\u65E5"],
    "8-6": ["\u56FD\u9645\u7535\u5F71\u8282"],
    "8-8": ["\u5168\u6C11\u5065\u8EAB\u65E5"],
    "8-9": ["\u56FD\u9645\u571F\u8457\u4EBA\u65E5"],
    "8-12": ["\u56FD\u9645\u9752\u5E74\u8282"],
    "8-14": ["\u7EFF\u8272\u60C5\u4EBA\u8282"],
    "8-19": ["\u4E16\u754C\u4EBA\u9053\u4E3B\u4E49\u65E5", "\u4E2D\u56FD\u533B\u5E08\u8282"],
    "8-22": ["\u9093\u5C0F\u5E73\u8BDE\u8FB0\u7EAA\u5FF5\u65E5"],
    "8-29": ["\u5168\u56FD\u6D4B\u7ED8\u6CD5\u5BA3\u4F20\u65E5"],
    "9-3": ["\u4E2D\u56FD\u6297\u65E5\u6218\u4E89\u80DC\u5229\u7EAA\u5FF5\u65E5"],
    "9-5": ["\u4E2D\u534E\u6148\u5584\u65E5"],
    "9-8": ["\u4E16\u754C\u626B\u76F2\u65E5"],
    "9-9": ["\u6BDB\u6CFD\u4E1C\u901D\u4E16\u7EAA\u5FF5\u65E5", "\u5168\u56FD\u62D2\u7EDD\u9152\u9A7E\u65E5"],
    "9-14": ["\u4E16\u754C\u6E05\u6D01\u5730\u7403\u65E5", "\u76F8\u7247\u60C5\u4EBA\u8282"],
    "9-15": ["\u56FD\u9645\u6C11\u4E3B\u65E5"],
    "9-16": ["\u56FD\u9645\u81ED\u6C27\u5C42\u4FDD\u62A4\u65E5"],
    "9-17": ["\u4E16\u754C\u9A91\u884C\u65E5"],
    "9-18": ["\u4E5D\u4E00\u516B\u4E8B\u53D8\u7EAA\u5FF5\u65E5"],
    "9-20": ["\u5168\u56FD\u7231\u7259\u65E5"],
    "9-21": ["\u56FD\u9645\u548C\u5E73\u65E5"],
    "9-27": ["\u4E16\u754C\u65C5\u6E38\u65E5"],
    "9-30": ["\u4E2D\u56FD\u70C8\u58EB\u7EAA\u5FF5\u65E5"],
    "10-1": ["\u56FD\u9645\u8001\u5E74\u4EBA\u65E5"],
    "10-2": ["\u56FD\u9645\u975E\u66B4\u529B\u65E5"],
    "10-4": ["\u4E16\u754C\u52A8\u7269\u65E5"],
    "10-11": ["\u56FD\u9645\u5973\u7AE5\u65E5"],
    "10-10": ["\u8F9B\u4EA5\u9769\u547D\u7EAA\u5FF5\u65E5"],
    "10-13": ["\u56FD\u9645\u51CF\u8F7B\u81EA\u7136\u707E\u5BB3\u65E5", "\u4E2D\u56FD\u5C11\u5E74\u5148\u950B\u961F\u8BDE\u8FB0\u65E5"],
    "10-14": ["\u8461\u8404\u9152\u60C5\u4EBA\u8282"],
    "10-16": ["\u4E16\u754C\u7CAE\u98DF\u65E5"],
    "10-17": ["\u5168\u56FD\u6276\u8D2B\u65E5"],
    "10-20": ["\u4E16\u754C\u7EDF\u8BA1\u65E5"],
    "10-24": ["\u4E16\u754C\u53D1\u5C55\u4FE1\u606F\u65E5", "\u7A0B\u5E8F\u5458\u8282"],
    "10-25": ["\u6297\u7F8E\u63F4\u671D\u7EAA\u5FF5\u65E5"],
    "11-5": ["\u4E16\u754C\u6D77\u5578\u65E5"],
    "11-8": ["\u8BB0\u8005\u8282"],
    "11-9": ["\u5168\u56FD\u6D88\u9632\u65E5"],
    "11-11": ["\u5149\u68CD\u8282"],
    "11-12": ["\u5B59\u4E2D\u5C71\u8BDE\u8FB0\u7EAA\u5FF5\u65E5"],
    "11-14": ["\u7535\u5F71\u60C5\u4EBA\u8282"],
    "11-16": ["\u56FD\u9645\u5BBD\u5BB9\u65E5"],
    "11-17": ["\u56FD\u9645\u5927\u5B66\u751F\u8282"],
    "11-19": ["\u4E16\u754C\u5395\u6240\u65E5"],
    "11-28": ["\u6069\u683C\u65AF\u8BDE\u8FB0\u7EAA\u5FF5\u65E5"],
    "11-29": ["\u56FD\u9645\u58F0\u63F4\u5DF4\u52D2\u65AF\u5766\u4EBA\u6C11\u65E5"],
    "12-1": ["\u4E16\u754C\u827E\u6ECB\u75C5\u65E5"],
    "12-2": ["\u5168\u56FD\u4EA4\u901A\u5B89\u5168\u65E5"],
    "12-3": ["\u4E16\u754C\u6B8B\u75BE\u4EBA\u65E5"],
    "12-4": ["\u5168\u56FD\u6CD5\u5236\u5BA3\u4F20\u65E5"],
    "12-5": ["\u4E16\u754C\u5F31\u80FD\u4EBA\u58EB\u65E5", "\u56FD\u9645\u5FD7\u613F\u4EBA\u5458\u65E5"],
    "12-7": ["\u56FD\u9645\u6C11\u822A\u65E5"],
    "12-9": ["\u4E16\u754C\u8DB3\u7403\u65E5", "\u56FD\u9645\u53CD\u8150\u8D25\u65E5"],
    "12-10": ["\u4E16\u754C\u4EBA\u6743\u65E5"],
    "12-11": ["\u56FD\u9645\u5C71\u5CB3\u65E5"],
    "12-12": ["\u897F\u5B89\u4E8B\u53D8\u7EAA\u5FF5\u65E5"],
    "12-13": ["\u56FD\u5BB6\u516C\u796D\u65E5"],
    "12-14": ["\u62E5\u62B1\u60C5\u4EBA\u8282"],
    "12-18": ["\u56FD\u9645\u79FB\u5F99\u8005\u65E5"],
    "12-26": ["\u6BDB\u6CFD\u4E1C\u8BDE\u8FB0\u7EAA\u5FF5\u65E5"]
  };
  SolarUtil.WEEK_FESTIVAL = {
    "3-0-1": "\u5168\u56FD\u4E2D\u5C0F\u5B66\u751F\u5B89\u5168\u6559\u80B2\u65E5",
    "5-2-0": "\u6BCD\u4EB2\u8282",
    "5-3-0": "\u5168\u56FD\u52A9\u6B8B\u65E5",
    "6-3-0": "\u7236\u4EB2\u8282",
    "9-3-6": "\u5168\u6C11\u56FD\u9632\u6559\u80B2\u65E5",
    "10-1-1": "\u4E16\u754C\u4F4F\u623F\u65E5",
    "11-4-4": "\u611F\u6069\u8282"
  };
  var SolarWeek = class _SolarWeek {
    static fromYmd(year, month, day, start) {
      return new _SolarWeek(year, month, day, start);
    }
    static fromDate(date, start) {
      return _SolarWeek.fromYmd(date.getFullYear(), date.getMonth() + 1, date.getDate(), start);
    }
    constructor(year, month, day, start) {
      this._year = year;
      this._month = month;
      this._day = day;
      this._start = start;
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    getDay() {
      return this._day;
    }
    getStart() {
      return this._start;
    }
    getIndex() {
      let offset = Solar.fromYmd(this._year, this._month, 1).getWeek() - this._start;
      if (offset < 0) {
        offset += 7;
      }
      return Math.ceil((this._day + offset) / 7);
    }
    getIndexInYear() {
      let offset = Solar.fromYmd(this._year, 1, 1).getWeek() - this._start;
      if (offset < 0) {
        offset += 7;
      }
      return Math.ceil((SolarUtil.getDaysInYear(this._year, this._month, this._day) + offset) / 7);
    }
    next(weeks, separateMonth) {
      const start = this._start;
      if (0 === weeks) {
        return _SolarWeek.fromYmd(this._year, this._month, this._day, start);
      }
      let solar = Solar.fromYmd(this._year, this._month, this._day);
      if (separateMonth) {
        let n = weeks;
        let week = _SolarWeek.fromYmd(this._year, this._month, this._day, start);
        let month = this._month;
        const plus = n > 0;
        while (0 !== n) {
          solar = solar.next(plus ? 7 : -7);
          week = _SolarWeek.fromYmd(solar.getYear(), solar.getMonth(), solar.getDay(), start);
          let weekMonth = week.getMonth();
          if (month !== weekMonth) {
            const index = week.getIndex();
            if (plus) {
              if (1 === index) {
                const firstDay = week.getFirstDay();
                week = _SolarWeek.fromYmd(firstDay.getYear(), firstDay.getMonth(), firstDay.getDay(), start);
                weekMonth = week.getMonth();
              } else {
                solar = Solar.fromYmd(week.getYear(), week.getMonth(), 1);
                week = _SolarWeek.fromYmd(solar.getYear(), solar.getMonth(), solar.getDay(), start);
              }
            } else {
              if (SolarUtil.getWeeksOfMonth(week.getYear(), week.getMonth(), start) === index) {
                const lastDay = week.getFirstDay().next(6);
                week = _SolarWeek.fromYmd(lastDay.getYear(), lastDay.getMonth(), lastDay.getDay(), start);
                weekMonth = week.getMonth();
              } else {
                solar = Solar.fromYmd(week.getYear(), week.getMonth(), SolarUtil.getDaysOfMonth(week.getYear(), week.getMonth()));
                week = _SolarWeek.fromYmd(solar.getYear(), solar.getMonth(), solar.getDay(), start);
              }
            }
            month = weekMonth;
          }
          n -= plus ? 1 : -1;
        }
        return week;
      } else {
        solar = solar.next(weeks * 7);
        return _SolarWeek.fromYmd(solar.getYear(), solar.getMonth(), solar.getDay(), start);
      }
    }
    getFirstDay() {
      const solar = Solar.fromYmd(this._year, this._month, this._day);
      let prev = solar.getWeek() - this._start;
      if (prev < 0) {
        prev += 7;
      }
      return solar.next(-prev);
    }
    getFirstDayInMonth() {
      let index = 0;
      const days = this.getDays();
      for (let i = 0; i < days.length; i++) {
        if (this._month === days[i].getMonth()) {
          index = i;
          break;
        }
      }
      return days[index];
    }
    getDays() {
      const firstDay = this.getFirstDay();
      const l = [];
      l.push(firstDay);
      for (let i = 1; i < 7; i++) {
        l.push(firstDay.next(i));
      }
      return l;
    }
    getDaysInMonth() {
      const days = this.getDays();
      const l = [];
      for (let i = 0; i < days.length; i++) {
        const day = days[i];
        if (this._month !== day.getMonth()) {
          continue;
        }
        l.push(day);
      }
      return l;
    }
    toString() {
      return `${this.getYear()}.${this.getMonth()}.${this.getIndex()}`;
    }
    toFullString() {
      return `${this.getYear()}\u5E74${this.getMonth()}\u6708\u7B2C${this.getIndex()}\u5468`;
    }
  };
  var _LunarUtil = class {
    static getTimeZhiIndex(hm) {
      if (!hm) {
        return 0;
      }
      if (hm.length > 5) {
        hm = hm.substring(0, 5);
      }
      let x = 1;
      for (let i = 1; i < 22; i += 2) {
        if (hm >= (i < 10 ? "0" : "") + i + ":00" && hm <= (i + 1 < 10 ? "0" : "") + (i + 1) + ":59") {
          return x;
        }
        x++;
      }
      return 0;
    }
    static convertTime(hm) {
      return _LunarUtil.ZHI[_LunarUtil.getTimeZhiIndex(hm) + 1];
    }
    static getJiaZiIndex(ganZhi) {
      return _LunarUtil.index(ganZhi, _LunarUtil.JIA_ZI, 0);
    }
    static hex(n) {
      let hex = n.toString(16);
      if (hex.length < 2) {
        hex = "0" + hex;
      }
      return hex.toUpperCase();
    }
    static getDayYi(monthGanZhi, dayGanZhi) {
      const l = [];
      const day = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(dayGanZhi));
      const month = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(monthGanZhi));
      let right = _LunarUtil.DAY_YI_JI;
      let index = right.indexOf(day + "=");
      while (index > -1) {
        right = right.substring(index + 3);
        let left = right;
        if (left.indexOf("=") > -1) {
          left = left.substring(0, left.indexOf("=") - 2);
        }
        let matched = false;
        const months = left.substring(0, left.indexOf(":"));
        for (let i = 0, j = months.length; i < j; i += 2) {
          if (months.substring(i, i + 2) == month) {
            matched = true;
            break;
          }
        }
        if (matched) {
          let ys = left.substring(left.indexOf(":") + 1);
          ys = ys.substring(0, ys.indexOf(","));
          for (let i = 0, j = ys.length; i < j; i += 2) {
            l.push(_LunarUtil.YI_JI[parseInt(ys.substring(i, i + 2), 16)]);
          }
          break;
        }
        index = right.indexOf(day + "=");
      }
      if (l.length < 1) {
        l.push(_LunarUtil.SHEN_SHA[0]);
      }
      return l;
    }
    static getDayJi(monthGanZhi, dayGanZhi) {
      const l = [];
      const day = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(dayGanZhi));
      const month = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(monthGanZhi));
      let right = _LunarUtil.DAY_YI_JI;
      let index = right.indexOf(day + "=");
      while (index > -1) {
        right = right.substring(index + 3);
        let left = right;
        if (left.indexOf("=") > -1) {
          left = left.substring(0, left.indexOf("=") - 2);
        }
        let matched = false;
        const months = left.substring(0, left.indexOf(":"));
        for (let i = 0, j = months.length; i < j; i += 2) {
          if (months.substring(i, i + 2) == month) {
            matched = true;
            break;
          }
        }
        if (matched) {
          const js = left.substring(left.indexOf(",") + 1);
          for (let i = 0, j = js.length; i < j; i += 2) {
            l.push(_LunarUtil.YI_JI[parseInt(js.substring(i, i + 2), 16)]);
          }
          break;
        }
        index = right.indexOf(day + "=");
      }
      if (l.length < 1) {
        l.push(_LunarUtil.SHEN_SHA[0]);
      }
      return l;
    }
    static getDayJiShen(monthZhiIndex, dayGanZhi) {
      const l = [];
      let m = monthZhiIndex - 2;
      if (m < 0) {
        m += 12;
      }
      let index = _LunarUtil.getJiaZiIndex(dayGanZhi).toString(16).toUpperCase();
      if (index.length < 2) {
        index = "0" + index;
      }
      const matcher = new RegExp(`;${index}(.[^;]*)`, "g").exec(_LunarUtil.DAY_SHEN_SHA[m]);
      if (matcher) {
        const data = matcher[1];
        for (let i = 0, j = data.length; i < j; i += 2) {
          const n = parseInt(data.substring(i, i + 2), 16);
          if (n < 60) {
            l.push(_LunarUtil.SHEN_SHA[n + 1]);
          }
        }
      }
      if (l.length < 1) {
        l.push(_LunarUtil.SHEN_SHA[0]);
      }
      return l;
    }
    static getDayXiongSha(monthZhiIndex, dayGanZhi) {
      const l = [];
      let m = monthZhiIndex - 2;
      if (m < 0) {
        m += 12;
      }
      let index = _LunarUtil.getJiaZiIndex(dayGanZhi).toString(16).toUpperCase();
      if (index.length < 2) {
        index = "0" + index;
      }
      const matcher = new RegExp(`;${index}(.[^;]*)`, "g").exec(_LunarUtil.DAY_SHEN_SHA[m]);
      if (matcher) {
        const data = matcher[1];
        for (let i = 0, j = data.length; i < j; i += 2) {
          const n = parseInt(data.substring(i, i + 2), 16);
          if (n >= 60) {
            l.push(_LunarUtil.SHEN_SHA[n + 1]);
          }
        }
      }
      if (l.length < 1) {
        l.push(_LunarUtil.SHEN_SHA[0]);
      }
      return l;
    }
    static getTimeYi(dayGanZhi, timeGanZhi) {
      const l = [];
      const day = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(dayGanZhi));
      const time = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(timeGanZhi));
      const index = _LunarUtil.TIME_YI_JI.indexOf(day + time + "=");
      if (index > -1) {
        let left = _LunarUtil.TIME_YI_JI.substring(index + 5);
        if (left.indexOf("=") > -1) {
          left = left.substring(0, left.indexOf("=") - 4);
        }
        const ys = left.substring(0, left.indexOf(","));
        for (let i = 0, j = ys.length; i < j; i += 2) {
          l.push(_LunarUtil.YI_JI[parseInt(ys.substring(i, i + 2), 16)]);
        }
      }
      if (l.length < 1) {
        l.push(_LunarUtil.SHEN_SHA[0]);
      }
      return l;
    }
    static getTimeJi(dayGanZhi, timeGanZhi) {
      const l = [];
      const day = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(dayGanZhi));
      const time = _LunarUtil.hex(_LunarUtil.getJiaZiIndex(timeGanZhi));
      const index = _LunarUtil.TIME_YI_JI.indexOf(day + time + "=");
      if (index > -1) {
        let left = _LunarUtil.TIME_YI_JI.substring(index + 5);
        if (left.indexOf("=") > -1) {
          left = left.substring(0, left.indexOf("=") - 4);
        }
        const js = left.substring(left.indexOf(",") + 1);
        for (let i = 0, j = js.length; i < j; i += 2) {
          l.push(_LunarUtil.YI_JI[parseInt(js.substring(i, i + 2), 16)]);
        }
      }
      if (l.length < 1) {
        l.push(_LunarUtil.SHEN_SHA[0]);
      }
      return l;
    }
    static getXunIndex(ganZhi) {
      const gan = _LunarUtil.find(ganZhi, _LunarUtil.GAN);
      const zhi = _LunarUtil.find(ganZhi, _LunarUtil.ZHI);
      let diff = gan.index - zhi.index;
      if (diff < 0) {
        diff += 12;
      }
      return Math.floor(diff / 2);
    }
    static getXun(ganZhi) {
      return _LunarUtil.XUN[_LunarUtil.getXunIndex(ganZhi)];
    }
    static getXunKong(ganZhi) {
      return _LunarUtil.XUN_KONG[_LunarUtil.getXunIndex(ganZhi)];
    }
    static find(s, arr) {
      for (let i = 0, j = arr.length; i < j; i++) {
        const v = arr[i];
        if (v.length < 1) {
          continue;
        }
        if (s.indexOf(v) > -1) {
          return {
            index: i,
            value: v
          };
        }
      }
      return null;
    }
    static index(name, names, offset) {
      for (let i = 0, j = names.length; i < j; i++) {
        if (names[i] === name) {
          return i + offset;
        }
      }
      return -1;
    }
  };
  var LunarUtil = _LunarUtil;
  LunarUtil.BASE_MONTH_ZHI_INDEX = 2;
  LunarUtil.XUN = [
    "{jz.jiaZi}",
    "{jz.jiaXu}",
    "{jz.jiaShen}",
    "{jz.jiaWu}",
    "{jz.jiaChen}",
    "{jz.jiaYin}"
  ];
  LunarUtil.XUN_KONG = [
    "{dz.xu}{dz.hai}",
    "{dz.shen}{dz.you}",
    "{dz.wu}{dz.wei}",
    "{dz.chen}{dz.si}",
    "{dz.yin}{dz.mao}",
    "{dz.zi}{dz.chou}"
  ];
  LunarUtil.CHANG_SHENG = [
    "{ds.changSheng}",
    "{ds.muYu}",
    "{ds.guanDai}",
    "{ds.linGuan}",
    "{ds.diWang}",
    "{ds.shuai}",
    "{ds.bing}",
    "{ds.si}",
    "{ds.mu}",
    "{ds.jue}",
    "{ds.tai}",
    "{ds.yang}"
  ];
  LunarUtil.MONTH_ZHI = [
    "",
    "{dz.yin}",
    "{dz.mao}",
    "{dz.chen}",
    "{dz.si}",
    "{dz.wu}",
    "{dz.wei}",
    "{dz.shen}",
    "{dz.you}",
    "{dz.xu}",
    "{dz.hai}",
    "{dz.zi}",
    "{dz.chou}"
  ];
  LunarUtil.JIE_QI = [
    "{jq.dongZhi}",
    "{jq.xiaoHan}",
    "{jq.daHan}",
    "{jq.liChun}",
    "{jq.yuShui}",
    "{jq.jingZhe}",
    "{jq.chunFen}",
    "{jq.qingMing}",
    "{jq.guYu}",
    "{jq.liXia}",
    "{jq.xiaoMan}",
    "{jq.mangZhong}",
    "{jq.xiaZhi}",
    "{jq.xiaoShu}",
    "{jq.daShu}",
    "{jq.liQiu}",
    "{jq.chuShu}",
    "{jq.baiLu}",
    "{jq.qiuFen}",
    "{jq.hanLu}",
    "{jq.shuangJiang}",
    "{jq.liDong}",
    "{jq.xiaoXue}",
    "{jq.daXue}"
  ];
  LunarUtil.JIE_QI_IN_USE = [
    "DA_XUE",
    "{jq.dongZhi}",
    "{jq.xiaoHan}",
    "{jq.daHan}",
    "{jq.liChun}",
    "{jq.yuShui}",
    "{jq.jingZhe}",
    "{jq.chunFen}",
    "{jq.qingMing}",
    "{jq.guYu}",
    "{jq.liXia}",
    "{jq.xiaoMan}",
    "{jq.mangZhong}",
    "{jq.xiaZhi}",
    "{jq.xiaoShu}",
    "{jq.daShu}",
    "{jq.liQiu}",
    "{jq.chuShu}",
    "{jq.baiLu}",
    "{jq.qiuFen}",
    "{jq.hanLu}",
    "{jq.shuangJiang}",
    "{jq.liDong}",
    "{jq.xiaoXue}",
    "{jq.daXue}",
    "DONG_ZHI",
    "XIAO_HAN",
    "DA_HAN",
    "LI_CHUN",
    "YU_SHUI",
    "JING_ZHE"
  ];
  LunarUtil.LIU_YAO = [
    "{ly.xianSheng}",
    "{ly.youYin}",
    "{ly.xianFu}",
    "{ly.foMie}",
    "{ly.daAn}",
    "{ly.chiKou}"
  ];
  LunarUtil.HOU = [
    "{h.first}",
    "{h.second}",
    "{h.third}"
  ];
  LunarUtil.WU_HOU = [
    "{h.qiuYinJie}",
    "{h.miJiao}",
    "{h.shuiQuan}",
    "{h.yanBei}",
    "{h.queShi}",
    "{h.zhiShi}",
    "{h.jiShi}",
    "{h.zhengNiao}",
    "{h.shuiZe}",
    "{h.dongFeng}",
    "{h.zheChongShiZhen}",
    "{h.yuZhi}",
    "{h.taJi}",
    "{h.houYan}",
    "{h.caoMuMengDong}",
    "{h.taoShi}",
    "{h.cangGeng}",
    "{h.yingHua}",
    "{h.xuanNiaoZhi}",
    "{h.leiNai}",
    "{h.shiDian}",
    "{h.tongShi}",
    "{h.tianShu}",
    "{h.hongShi}",
    "{h.pingShi}",
    "{h.mingJiu}",
    "{h.daiSheng}",
    "{h.louGuo}",
    "{h.qiuYinChu}",
    "{h.wangGua}",
    "{h.kuCai}",
    "{h.miCao}",
    "{h.maiQiu}",
    "{h.tangLang}",
    "{h.juShi}",
    "{h.fanShe}",
    "{h.luJia}",
    "{h.tiaoShi}",
    "{h.banXia}",
    "{h.wenFeng}",
    "{h.xiShuai}",
    "{h.yingShi}",
    "{h.fuCao}",
    "{h.tuRun}",
    "{h.daYu}",
    "{h.liangFeng}",
    "{h.baiLu}",
    "{h.hanChan}",
    "{h.yingNai}",
    "{h.tianDi}",
    "{h.heNai}",
    "{h.hongYanLai}",
    "{h.xuanNiaoGui}",
    "{h.qunNiao}",
    "{h.leiShi}",
    "{h.zheChongPiHu}",
    "{h.shuiShiHe}",
    "{h.hongYanLaiBin}",
    "{h.queRu}",
    "{h.juYou}",
    "{h.caiNai}",
    "{h.caoMuHuangLuo}",
    "{h.zheChongXianFu}",
    "{h.shuiShiBing}",
    "{h.diShi}",
    "{h.zhiRu}",
    "{h.hongCang}",
    "{h.tianQi}",
    "{h.biSe}",
    "{h.heDan}",
    "{h.huShi}",
    "{h.liTing}"
  ];
  LunarUtil.GAN = ["", "{tg.jia}", "{tg.yi}", "{tg.bing}", "{tg.ding}", "{tg.wu}", "{tg.ji}", "{tg.geng}", "{tg.xin}", "{tg.ren}", "{tg.gui}"];
  LunarUtil.POSITION_XI = ["", "{bg.gen}", "{bg.qian}", "{bg.kun}", "{bg.li}", "{bg.xun}", "{bg.gen}", "{bg.qian}", "{bg.kun}", "{bg.li}", "{bg.xun}"];
  LunarUtil.POSITION_YANG_GUI = ["", "{bg.kun}", "{bg.kun}", "{bg.dui}", "{bg.qian}", "{bg.gen}", "{bg.kan}", "{bg.li}", "{bg.gen}", "{bg.zhen}", "{bg.xun}"];
  LunarUtil.POSITION_YIN_GUI = ["", "{bg.gen}", "{bg.kan}", "{bg.qian}", "{bg.dui}", "{bg.kun}", "{bg.kun}", "{bg.gen}", "{bg.li}", "{bg.xun}", "{bg.zhen}"];
  LunarUtil.POSITION_FU = ["", "{bg.xun}", "{bg.xun}", "{bg.zhen}", "{bg.zhen}", "{bg.kan}", "{bg.li}", "{bg.kun}", "{bg.kun}", "{bg.qian}", "{bg.dui}"];
  LunarUtil.POSITION_FU_2 = ["", "{bg.kan}", "{bg.kun}", "{bg.qian}", "{bg.xun}", "{bg.gen}", "{bg.kan}", "{bg.kun}", "{bg.qian}", "{bg.xun}", "{bg.gen}"];
  LunarUtil.POSITION_CAI = ["", "{bg.gen}", "{bg.gen}", "{bg.kun}", "{bg.kun}", "{bg.kan}", "{bg.kan}", "{bg.zhen}", "{bg.zhen}", "{bg.li}", "{bg.li}"];
  LunarUtil.POSITION_TAI_SUI_YEAR = ["{bg.kan}", "{bg.gen}", "{bg.gen}", "{bg.zhen}", "{bg.xun}", "{bg.xun}", "{bg.li}", "{bg.kun}", "{bg.kun}", "{bg.dui}", "{bg.kan}", "{bg.kan}"];
  LunarUtil.POSITION_GAN = ["{bg.zhen}", "{bg.zhen}", "{bg.li}", "{bg.li}", "{ps.center}", "{ps.center}", "{bg.dui}", "{bg.dui}", "{bg.kan}", "{bg.kan}"];
  LunarUtil.POSITION_ZHI = ["{bg.kan}", "{ps.center}", "{bg.zhen}", "{bg.zhen}", "{ps.center}", "{bg.li}", "{bg.li}", "{ps.center}", "{bg.dui}", "{bg.dui}", "{ps.center}", "{bg.kan}"];
  LunarUtil.POSITION_TAI_DAY = [
    "{ts.zhan}{ts.men}{ts.dui} {ps.wai}{ps.dongNan}",
    "{ts.dui}{ts.mo}{ts.ce} {ps.wai}{ps.dongNan}",
    "{ts.chu}{ts.zao}{ts.lu} {ps.wai}{ps.zhengNan}",
    "{ts.cangKu}{ts.men} {ps.wai}{ps.zhengNan}",
    "{ts.fang}{ts.chuang}{ts.xi} {ps.wai}{ps.zhengNan}",
    "{ts.zhan}{ts.men}{ts.chuang} {ps.wai}{ps.zhengNan}",
    "{ts.zhan}{ts.dui}{ts.mo} {ps.wai}{ps.zhengNan}",
    "{ts.chu}{ts.zao}{ts.ce} {ps.wai}{ps.xiNan}",
    "{ts.cangKu}{ts.lu} {ps.wai}{ps.xiNan}",
    "{ts.fang}{ts.chuang}{ts.men} {ps.wai}{ps.xiNan}",
    "{ts.zhan}{ts.men}{ts.xi} {ps.wai}{ps.xiNan}",
    "{ts.dui}{ts.mo}{ts.chuang} {ps.wai}{ps.xiNan}",
    "{ts.chu}{ts.zao}{ts.dui} {ps.wai}{ps.xiNan}",
    "{ts.cangKu}{ts.ce} {ps.wai}{ps.zhengXi}",
    "{ts.fang}{ts.chuang}{ts.lu} {ps.wai}{ps.zhengXi}",
    "{ts.zhan}{ts.daMen} {ps.wai}{ps.zhengXi}",
    "{ts.dui}{ts.mo}{ts.xi} {ps.wai}{ps.zhengXi}",
    "{ts.chu}{ts.zao}{ts.chuang} {ps.wai}{ps.zhengXi}",
    "{ts.cangKu}{ts.dui} {ps.wai}{ps.xiBei}",
    "{ts.fang}{ts.chuang}{ts.ce} {ps.wai}{ps.xiBei}",
    "{ts.zhan}{ts.men}{ts.lu} {ps.wai}{ps.xiBei}",
    "{ts.dui}{ts.mo}{ts.men} {ps.wai}{ps.xiBei}",
    "{ts.chu}{ts.zao}{ts.xi} {ps.wai}{ps.xiBei}",
    "{ts.cangKu}{ts.chuang} {ps.wai}{ps.xiBei}",
    "{ts.fang}{ts.chuang}{ts.dui} {ps.wai}{ps.zhengBei}",
    "{ts.zhan}{ts.men}{ts.ce} {ps.wai}{ps.zhengBei}",
    "{ts.dui}{ts.mo}{ts.lu} {ps.wai}{ps.zhengBei}",
    "{ts.chu}{ts.zao}{ts.men} {ps.wai}{ps.zhengBei}",
    "{ts.cangKu}{ts.xi} {ps.wai}{ps.zhengBei}",
    "{ts.zhan}{ts.fang}{ts.chuang} {ps.fangNei}{ps.bei}",
    "{ts.zhan}{ts.men}{ts.dui} {ps.fangNei}{ps.bei}",
    "{ts.dui}{ts.mo}{ts.ce} {ps.fangNei}{ps.bei}",
    "{ts.chu}{ts.zao}{ts.lu} {ps.fangNei}{ps.bei}",
    "{ts.cangKu}{ts.men} {ps.fangNei}{ps.bei}",
    "{ts.fang}{ts.chuang}{ts.xi} {ps.fangNei}{ps.center}",
    "{ts.zhan}{ts.men}{ts.chuang} {ps.fangNei}{ps.center}",
    "{ts.zhan}{ts.dui}{ts.mo} {ps.fangNei}{ps.nan}",
    "{ts.chu}{ts.zao}{ts.ce} {ps.fangNei}{ps.nan}",
    "{ts.cangKu}{ts.lu} {ps.fangNei}{ps.nan}",
    "{ts.fang}{ts.chuang}{ts.men} {ps.fangNei}{ps.xi}",
    "{ts.zhan}{ts.men}{ts.xi} {ps.fangNei}{ps.dong}",
    "{ts.dui}{ts.mo}{ts.chuang} {ps.fangNei}{ps.dong}",
    "{ts.chu}{ts.zao}{ts.dui} {ps.fangNei}{ps.dong}",
    "{ts.cangKu}{ts.ce} {ps.fangNei}{ps.dong}",
    "{ts.fang}{ts.chuang}{ts.lu} {ps.fangNei}{ps.center}",
    "{ts.zhan}{ts.daMen} {ps.wai}{ps.dongBei}",
    "{ts.dui}{ts.mo}{ts.xi} {ps.wai}{ps.dongBei}",
    "{ts.chu}{ts.zao}{ts.chuang} {ps.wai}{ps.dongBei}",
    "{ts.cangKu}{ts.dui} {ps.wai}{ps.dongBei}",
    "{ts.fang}{ts.chuang}{ts.ce} {ps.wai}{ps.dongBei}",
    "{ts.zhan}{ts.men}{ts.lu} {ps.wai}{ps.dongBei}",
    "{ts.dui}{ts.mo}{ts.men} {ps.wai}{ps.zhengDong}",
    "{ts.chu}{ts.zao}{ts.xi} {ps.wai}{ps.zhengDong}",
    "{ts.cangKu}{ts.chuang} {ps.wai}{ps.zhengDong}",
    "{ts.fang}{ts.chuang}{ts.dui} {ps.wai}{ps.zhengDong}",
    "{ts.zhan}{ts.men}{ts.ce} {ps.wai}{ps.zhengDong}",
    "{ts.dui}{ts.mo}{ts.lu} {ps.wai}{ps.dongNan}",
    "{ts.chu}{ts.zao}{ts.men} {ps.wai}{ps.dongNan}",
    "{ts.cangKu}{ts.xi} {ps.wai}{ps.dongNan}",
    "{ts.zhan}{ts.fang}{ts.chuang} {ps.wai}{ps.dongNan}"
  ];
  LunarUtil.POSITION_TAI_MONTH = [
    "{ts.zhan}{ts.fang}{ts.chuang}",
    "{ts.zhan}{ts.hu}{ts.win}",
    "{ts.zhan}{ts.men}{ts.tang}",
    "{ts.zhan}{ts.chu}{ts.zao}",
    "{ts.zhan}{ts.fang}{ts.chuang}",
    "{ts.zhan}{ts.chuang}{ts.cang}",
    "{ts.zhan}{ts.dui}{ts.mo}",
    "{ts.zhan}{ts.ce}{ts.hu}",
    "{ts.zhan}{ts.men}{ts.fang}",
    "{ts.zhan}{ts.fang}{ts.chuang}",
    "{ts.zhan}{ts.zao}{ts.lu}",
    "{ts.zhan}{ts.fang}{ts.chuang}"
  ];
  LunarUtil.ZHI = ["", "{dz.zi}", "{dz.chou}", "{dz.yin}", "{dz.mao}", "{dz.chen}", "{dz.si}", "{dz.wu}", "{dz.wei}", "{dz.shen}", "{dz.you}", "{dz.xu}", "{dz.hai}"];
  LunarUtil.ZHI_XING = [
    "",
    "{zx.jian}",
    "{zx.chu}",
    "{zx.man}",
    "{zx.ping}",
    "{zx.ding}",
    "{zx.zhi}",
    "{zx.po}",
    "{zx.wei}",
    "{zx.cheng}",
    "{zx.shou}",
    "{zx.kai}",
    "{zx.bi}"
  ];
  LunarUtil.JIA_ZI = [
    "{jz.jiaZi}",
    "{jz.yiChou}",
    "{jz.bingYin}",
    "{jz.dingMao}",
    "{jz.wuChen}",
    "{jz.jiSi}",
    "{jz.gengWu}",
    "{jz.xinWei}",
    "{jz.renShen}",
    "{jz.guiYou}",
    "{jz.jiaXu}",
    "{jz.yiHai}",
    "{jz.bingZi}",
    "{jz.dingChou}",
    "{jz.wuYin}",
    "{jz.jiMao}",
    "{jz.gengChen}",
    "{jz.xinSi}",
    "{jz.renWu}",
    "{jz.guiWei}",
    "{jz.jiaShen}",
    "{jz.yiYou}",
    "{jz.bingXu}",
    "{jz.dingHai}",
    "{jz.wuZi}",
    "{jz.jiChou}",
    "{jz.gengYin}",
    "{jz.xinMao}",
    "{jz.renChen}",
    "{jz.guiSi}",
    "{jz.jiaWu}",
    "{jz.yiWei}",
    "{jz.bingShen}",
    "{jz.dingYou}",
    "{jz.wuXu}",
    "{jz.jiHai}",
    "{jz.gengZi}",
    "{jz.xinChou}",
    "{jz.renYin}",
    "{jz.guiMao}",
    "{jz.jiaChen}",
    "{jz.yiSi}",
    "{jz.bingWu}",
    "{jz.dingWei}",
    "{jz.wuShen}",
    "{jz.jiYou}",
    "{jz.gengXu}",
    "{jz.xinHai}",
    "{jz.renZi}",
    "{jz.guiChou}",
    "{jz.jiaYin}",
    "{jz.yiMao}",
    "{jz.bingChen}",
    "{jz.dingSi}",
    "{jz.wuWu}",
    "{jz.jiWei}",
    "{jz.gengShen}",
    "{jz.xinYou}",
    "{jz.renXu}",
    "{jz.guiHai}"
  ];
  LunarUtil.CHANG_SHENG_OFFSET = {
    "{tg.jia}": 1,
    "{tg.bing}": 10,
    "{tg.wu}": 10,
    "{tg.geng}": 7,
    "{tg.ren}": 4,
    "{tg.yi}": 6,
    "{tg.ding}": 9,
    "{tg.ji}": 9,
    "{tg.xin}": 0,
    "{tg.gui}": 3
  };
  LunarUtil.TIAN_SHEN = ["", "{sn.qingLong}", "{sn.mingTang}", "{sn.tianXing}", "{sn.zhuQue}", "{sn.jinKui}", "{sn.tianDe}", "{sn.baiHu}", "{sn.yuTang}", "{sn.tianLao}", "{sn.xuanWu}", "{sn.siMing}", "{sn.gouChen}"];
  LunarUtil.ZHI_TIAN_SHEN_OFFSET = {
    "{dz.zi}": 4,
    "{dz.chou}": 2,
    "{dz.yin}": 0,
    "{dz.mao}": 10,
    "{dz.chen}": 8,
    "{dz.si}": 6,
    "{dz.wu}": 4,
    "{dz.wei}": 2,
    "{dz.shen}": 0,
    "{dz.you}": 10,
    "{dz.xu}": 8,
    "{dz.hai}": 6
  };
  LunarUtil.TIAN_SHEN_TYPE = {
    "{sn.qingLong}": "{s.huangDao}",
    "{sn.mingTang}": "{s.huangDao}",
    "{sn.jinKui}": "{s.huangDao}",
    "{sn.tianDe}": "{s.huangDao}",
    "{sn.yuTang}": "{s.huangDao}",
    "{sn.siMing}": "{s.huangDao}",
    "{sn.tianXing}": "{s.heiDao}",
    "{sn.zhuQue}": "{s.heiDao}",
    "{sn.baiHu}": "{s.heiDao}",
    "{sn.tianLao}": "{s.heiDao}",
    "{sn.xuanWu}": "{s.heiDao}",
    "{sn.gouChen}": "{s.heiDao}"
  };
  LunarUtil.TIAN_SHEN_TYPE_LUCK = {
    "{s.huangDao}": "{s.goodLuck}",
    "{s.heiDao}": "{s.badLuck}"
  };
  LunarUtil.LU = {
    "{tg.jia}": "{dz.yin}",
    "{tg.yi}": "{dz.mao}",
    "{tg.bing}": "{dz.si}",
    "{tg.ding}": "{dz.wu}",
    "{tg.wu}": "{dz.si}",
    "{tg.ji}": "{dz.wu}",
    "{tg.geng}": "{dz.shen}",
    "{tg.xin}": "{dz.you}",
    "{tg.ren}": "{dz.hai}",
    "{tg.gui}": "{dz.zi}",
    "{dz.yin}": "{tg.jia}",
    "{dz.mao}": "{tg.yi}",
    "{dz.si}": "{tg.bing},{tg.wu}",
    "{dz.wu}": "{tg.ding},{tg.ji}",
    "{dz.shen}": "{tg.geng}",
    "{dz.you}": "{tg.xin}",
    "{dz.hai}": "{tg.ren}",
    "{dz.zi}": "{tg.gui}"
  };
  LunarUtil.PENGZU_GAN = ["", "{tg.jia}\u4E0D\u5F00\u4ED3\u8D22\u7269\u8017\u6563", "{tg.yi}\u4E0D\u683D\u690D\u5343\u682A\u4E0D\u957F", "{tg.bing}\u4E0D\u4FEE\u7076\u5FC5\u89C1\u707E\u6B83", "{tg.ding}\u4E0D\u5243\u5934\u5934\u5FC5\u751F\u75AE", "{tg.wu}\u4E0D\u53D7\u7530\u7530\u4E3B\u4E0D\u7965", "{tg.ji}\u4E0D\u7834\u5238\u4E8C\u6BD4\u5E76\u4EA1", "{tg.geng}\u4E0D\u7ECF\u7EDC\u7EC7\u673A\u865A\u5F20", "{tg.xin}\u4E0D\u5408\u9171\u4E3B\u4EBA\u4E0D\u5C1D", "{tg.ren}\u4E0D\u6CF1\u6C34\u66F4\u96BE\u63D0\u9632", "{tg.gui}\u4E0D\u8BCD\u8BBC\u7406\u5F31\u654C\u5F3A"];
  LunarUtil.PENGZU_ZHI = ["", "{dz.zi}\u4E0D\u95EE\u535C\u81EA\u60F9\u7978\u6B83", "{dz.chou}\u4E0D\u51A0\u5E26\u4E3B\u4E0D\u8FD8\u4E61", "{dz.yin}\u4E0D\u796D\u7940\u795E\u9B3C\u4E0D\u5C1D", "{dz.mao}\u4E0D\u7A7F\u4E95\u6C34\u6CC9\u4E0D\u9999", "{dz.chen}\u4E0D\u54ED\u6CE3\u5FC5\u4E3B\u91CD\u4E27", "{dz.si}\u4E0D\u8FDC\u884C\u8D22\u7269\u4F0F\u85CF", "{dz.wu}\u4E0D\u82EB\u76D6\u5C4B\u4E3B\u66F4\u5F20", "{dz.wei}\u4E0D\u670D\u836F\u6BD2\u6C14\u5165\u80A0", "{dz.shen}\u4E0D\u5B89\u5E8A\u9B3C\u795F\u5165\u623F", "{dz.you}\u4E0D\u4F1A\u5BA2\u9189\u5750\u98A0\u72C2", "{dz.xu}\u4E0D\u5403\u72AC\u4F5C\u602A\u4E0A\u5E8A", "{dz.hai}\u4E0D\u5AC1\u5A36\u4E0D\u5229\u65B0\u90CE"];
  LunarUtil.NUMBER = ["{n.zero}", "{n.one}", "{n.two}", "{n.three}", "{n.four}", "{n.five}", "{n.six}", "{n.seven}", "{n.eight}", "{n.nine}", "{n.ten}", "{n.eleven}", "{n.twelve}"];
  LunarUtil.MONTH = [
    "",
    "{m.one}",
    "{m.two}",
    "{m.three}",
    "{m.four}",
    "{m.five}",
    "{m.six}",
    "{m.seven}",
    "{m.eight}",
    "{m.nine}",
    "{m.ten}",
    "{m.eleven}",
    "{m.twelve}"
  ];
  LunarUtil.SEASON = [
    "",
    "{od.first}{sz.chun}",
    "{od.second}{sz.chun}",
    "{od.third}{sz.chun}",
    "{od.first}{sz.xia}",
    "{od.second}{sz.xia}",
    "{od.third}{sz.xia}",
    "{od.first}{sz.qiu}",
    "{od.second}{sz.qiu}",
    "{od.third}{sz.qiu}",
    "{od.first}{sz.dong}",
    "{od.second}{sz.dong}",
    "{od.third}{sz.dong}"
  ];
  LunarUtil.SHENGXIAO = ["", "{sx.rat}", "{sx.ox}", "{sx.tiger}", "{sx.rabbit}", "{sx.dragon}", "{sx.snake}", "{sx.horse}", "{sx.goat}", "{sx.monkey}", "{sx.rooster}", "{sx.dog}", "{sx.pig}"];
  LunarUtil.DAY = [
    "",
    "{d.one}",
    "{d.two}",
    "{d.three}",
    "{d.four}",
    "{d.five}",
    "{d.six}",
    "{d.seven}",
    "{d.eight}",
    "{d.nine}",
    "{d.ten}",
    "{d.eleven}",
    "{d.twelve}",
    "{d.thirteen}",
    "{d.fourteen}",
    "{d.fifteen}",
    "{d.sixteen}",
    "{d.seventeen}",
    "{d.eighteen}",
    "{d.nighteen}",
    "{d.twenty}",
    "{d.twentyOne}",
    "{d.twentyTwo}",
    "{d.twentyThree}",
    "{d.twentyFour}",
    "{d.twentyFive}",
    "{d.twentySix}",
    "{d.twentySeven}",
    "{d.twentyEight}",
    "{d.twentyNine}",
    "{d.thirty}"
  ];
  LunarUtil.YUE_XIANG = [
    "",
    "{yx.shuo}",
    "{yx.jiShuo}",
    "{yx.eMeiXin}",
    "{yx.eMeiXin}",
    "{yx.eMei}",
    "{yx.xi}",
    "{yx.shangXian}",
    "{yx.shangXian}",
    "{yx.jiuYe}",
    "{yx.night}",
    "{yx.night}",
    "{yx.night}",
    "{yx.jianYingTu}",
    "{yx.xiaoWang}",
    "{yx.wang}",
    "{yx.jiWang}",
    "{yx.liDai}",
    "{yx.juDai}",
    "{yx.qinDai}",
    "{yx.gengDai}",
    "{yx.jianKuiTu}",
    "{yx.xiaXian}",
    "{yx.xiaXian}",
    "{yx.youMing}",
    "{yx.youMing}",
    "{yx.eMeiCan}",
    "{yx.eMeiCan}",
    "{yx.can}",
    "{yx.xiao}",
    "{yx.hui}"
  ];
  LunarUtil.XIU = {
    "{dz.shen}1": "{xx.bi}",
    "{dz.shen}2": "{xx.yi}",
    "{dz.shen}3": "{xx.ji}",
    "{dz.shen}4": "{xx.kui}",
    "{dz.shen}5": "{xx.gui}",
    "{dz.shen}6": "{xx.di}",
    "{dz.shen}0": "{xx.xu}",
    "{dz.zi}1": "{xx.bi}",
    "{dz.zi}2": "{xx.yi}",
    "{dz.zi}3": "{xx.ji}",
    "{dz.zi}4": "{xx.kui}",
    "{dz.zi}5": "{xx.gui}",
    "{dz.zi}6": "{xx.di}",
    "{dz.zi}0": "{xx.xu}",
    "{dz.chen}1": "{xx.bi}",
    "{dz.chen}2": "{xx.yi}",
    "{dz.chen}3": "{xx.ji}",
    "{dz.chen}4": "{xx.kui}",
    "{dz.chen}5": "{xx.gui}",
    "{dz.chen}6": "{xx.di}",
    "{dz.chen}0": "{xx.xu}",
    "{dz.si}1": "{xx.wei}",
    "{dz.si}2": "{xx.zi}",
    "{dz.si}3": "{xx.zhen}",
    "{dz.si}4": "{xx.dou}",
    "{dz.si}5": "{xx.lou}",
    "{dz.si}6": "{xx.liu}",
    "{dz.si}0": "{xx.fang}",
    "{dz.you}1": "{xx.wei}",
    "{dz.you}2": "{xx.zi}",
    "{dz.you}3": "{xx.zhen}",
    "{dz.you}4": "{xx.dou}",
    "{dz.you}5": "{xx.lou}",
    "{dz.you}6": "{xx.liu}",
    "{dz.you}0": "{xx.fang}",
    "{dz.chou}1": "{xx.wei}",
    "{dz.chou}2": "{xx.zi}",
    "{dz.chou}3": "{xx.zhen}",
    "{dz.chou}4": "{xx.dou}",
    "{dz.chou}5": "{xx.lou}",
    "{dz.chou}6": "{xx.liu}",
    "{dz.chou}0": "{xx.fang}",
    "{dz.yin}1": "{xx.xin}",
    "{dz.yin}2": "{xx.shi}",
    "{dz.yin}3": "{xx.can}",
    "{dz.yin}4": "{xx.jiao}",
    "{dz.yin}5": "{xx.niu}",
    "{dz.yin}6": "{xx.vei}",
    "{dz.yin}0": "{xx.xing}",
    "{dz.wu}1": "{xx.xin}",
    "{dz.wu}2": "{xx.shi}",
    "{dz.wu}3": "{xx.can}",
    "{dz.wu}4": "{xx.jiao}",
    "{dz.wu}5": "{xx.niu}",
    "{dz.wu}6": "{xx.vei}",
    "{dz.wu}0": "{xx.xing}",
    "{dz.xu}1": "{xx.xin}",
    "{dz.xu}2": "{xx.shi}",
    "{dz.xu}3": "{xx.can}",
    "{dz.xu}4": "{xx.jiao}",
    "{dz.xu}5": "{xx.niu}",
    "{dz.xu}6": "{xx.vei}",
    "{dz.xu}0": "{xx.xing}",
    "{dz.hai}1": "{xx.zhang}",
    "{dz.hai}2": "{xx.tail}",
    "{dz.hai}3": "{xx.qiang}",
    "{dz.hai}4": "{xx.jing}",
    "{dz.hai}5": "{xx.kang}",
    "{dz.hai}6": "{xx.nv}",
    "{dz.hai}0": "{xx.mao}",
    "{dz.mao}1": "{xx.zhang}",
    "{dz.mao}2": "{xx.tail}",
    "{dz.mao}3": "{xx.qiang}",
    "{dz.mao}4": "{xx.jing}",
    "{dz.mao}5": "{xx.kang}",
    "{dz.mao}6": "{xx.nv}",
    "{dz.mao}0": "{xx.mao}",
    "{dz.wei}1": "{xx.zhang}",
    "{dz.wei}2": "{xx.tail}",
    "{dz.wei}3": "{xx.qiang}",
    "{dz.wei}4": "{xx.jing}",
    "{dz.wei}5": "{xx.kang}",
    "{dz.wei}6": "{xx.nv}",
    "{dz.wei}0": "{xx.mao}"
  };
  LunarUtil.XIU_LUCK = {
    "{xx.jiao}": "{s.goodLuck}",
    "{xx.kang}": "{s.badLuck}",
    "{xx.di}": "{s.badLuck}",
    "{xx.fang}": "{s.goodLuck}",
    "{xx.xin}": "{s.badLuck}",
    "{xx.tail}": "{s.goodLuck}",
    "{xx.ji}": "{s.goodLuck}",
    "{xx.dou}": "{s.goodLuck}",
    "{xx.niu}": "{s.badLuck}",
    "{xx.nv}": "{s.badLuck}",
    "{xx.xu}": "{s.badLuck}",
    "{xx.wei}": "{s.badLuck}",
    "{xx.shi}": "{s.goodLuck}",
    "{xx.qiang}": "{s.goodLuck}",
    "{xx.kui}": "{s.badLuck}",
    "{xx.lou}": "{s.goodLuck}",
    "{xx.vei}": "{s.goodLuck}",
    "{xx.mao}": "{s.badLuck}",
    "{xx.bi}": "{s.goodLuck}",
    "{xx.zi}": "{s.badLuck}",
    "{xx.can}": "{s.goodLuck}",
    "{xx.jing}": "{s.goodLuck}",
    "{xx.gui}": "{s.badLuck}",
    "{xx.liu}": "{s.badLuck}",
    "{xx.xing}": "{s.badLuck}",
    "{xx.zhang}": "{s.goodLuck}",
    "{xx.yi}": "{s.badLuck}",
    "{xx.zhen}": "{s.goodLuck}"
  };
  LunarUtil.XIU_SONG = {
    "{xx.jiao}": "\u89D2\u661F\u9020\u4F5C\u4E3B\u8363\u660C\uFF0C\u5916\u8FDB\u7530\u8D22\u53CA\u5973\u90CE\uFF0C\u5AC1\u5A36\u5A5A\u59FB\u51FA\u8D35\u5B50\uFF0C\u6587\u4EBA\u53CA\u7B2C\u89C1\u541B\u738B\uFF0C\u60DF\u6709\u57CB\u846C\u4E0D\u53EF\u7528\uFF0C\u4E09\u5E74\u4E4B\u540E\u4E3B\u761F\u75AB\uFF0C\u8D77\u5DE5\u4FEE\u7B51\u575F\u57FA\u5730\uFF0C\u5802\u524D\u7ACB\u89C1\u4E3B\u4EBA\u51F6\u3002",
    "{xx.kang}": "\u4EA2\u661F\u9020\u4F5C\u957F\u623F\u5F53\uFF0C\u5341\u65E5\u4E4B\u4E2D\u4E3B\u6709\u6B83\uFF0C\u7530\u5730\u6D88\u78E8\u5B98\u5931\u804C\uFF0C\u63A5\u8FD0\u5B9A\u662F\u864E\u72FC\u4F24\uFF0C\u5AC1\u5A36\u5A5A\u59FB\u7528\u6B64\u65E5\uFF0C\u513F\u5B59\u65B0\u5987\u5B88\u7A7A\u623F\uFF0C\u57CB\u846C\u82E5\u8FD8\u7528\u6B64\u65E5\uFF0C\u5F53\u65F6\u5BB3\u7978\u4E3B\u91CD\u4F24\u3002",
    "{xx.di}": "\u6C10\u661F\u9020\u4F5C\u4E3B\u707E\u51F6\uFF0C\u8D39\u5C3D\u7530\u56ED\u4ED3\u5E93\u7A7A\uFF0C\u57CB\u846C\u4E0D\u53EF\u7528\u6B64\u65E5\uFF0C\u60AC\u7EF3\u540A\u9888\u7978\u91CD\u91CD\uFF0C\u82E5\u662F\u5A5A\u59FB\u79BB\u522B\u6563\uFF0C\u591C\u62DB\u6D6A\u5B50\u5165\u623F\u4E2D\uFF0C\u884C\u8239\u5FC5\u5B9A\u906D\u6C89\u6CA1\uFF0C\u66F4\u751F\u804B\u54D1\u5B50\u5B59\u7A77\u3002",
    "{xx.fang}": "\u623F\u661F\u9020\u4F5C\u7530\u56ED\u8FDB\uFF0C\u94B1\u8D22\u725B\u9A6C\u904D\u5C71\u5C97\uFF0C\u66F4\u62DB\u5916\u5904\u7530\u5E84\u5B85\uFF0C\u8363\u534E\u5BCC\u8D35\u798F\u7984\u5EB7\uFF0C\u57CB\u846C\u82E5\u7136\u7528\u6B64\u65E5\uFF0C\u9AD8\u5B98\u8FDB\u804C\u62DC\u541B\u738B\uFF0C\u5AC1\u5A36\u5AE6\u5A25\u81F3\u6708\u6BBF\uFF0C\u4E09\u5E74\u62B1\u5B50\u81F3\u671D\u5802\u3002",
    "{xx.xin}": "\u5FC3\u661F\u9020\u4F5C\u5927\u4E3A\u51F6\uFF0C\u66F4\u906D\u5211\u8BBC\u72F1\u56DA\u4E2D\uFF0C\u5FE4\u9006\u5B98\u975E\u5B85\u4EA7\u9000\uFF0C\u57CB\u846C\u5352\u66B4\u6B7B\u76F8\u4ECE\uFF0C\u5A5A\u59FB\u82E5\u662F\u7528\u6B64\u65E5\uFF0C\u5B50\u6B7B\u513F\u4EA1\u6CEA\u6EE1\u80F8\uFF0C\u4E09\u5E74\u4E4B\u5185\u8FDE\u906D\u7978\uFF0C\u4E8B\u4E8B\u6559\u541B\u6CA1\u59CB\u7EC8\u3002",
    "{xx.tail}": "\u5C3E\u661F\u9020\u4F5C\u4E3B\u5929\u6069\uFF0C\u5BCC\u8D35\u8363\u534E\u798F\u7984\u589E\uFF0C\u62DB\u8D22\u8FDB\u5B9D\u5174\u5BB6\u5B85\uFF0C\u548C\u5408\u5A5A\u59FB\u8D35\u5B50\u5B59\uFF0C\u57CB\u846C\u82E5\u80FD\u4F9D\u6B64\u65E5\uFF0C\u7537\u6E05\u5973\u6B63\u5B50\u5B59\u5174\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u7530\u5B85\uFF0C\u4EE3\u4EE3\u516C\u4FAF\u8FDC\u64AD\u540D\u3002",
    "{xx.ji}": "\u7B95\u661F\u9020\u4F5C\u4E3B\u9AD8\u5F3A\uFF0C\u5C81\u5C81\u5E74\u5E74\u5927\u5409\u660C\uFF0C\u57CB\u846C\u4FEE\u575F\u5927\u5409\u5229\uFF0C\u7530\u8695\u725B\u9A6C\u904D\u5C71\u5C97\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u7530\u5B85\uFF0C\u7BA7\u6EE1\u91D1\u94F6\u8C37\u6EE1\u4ED3\uFF0C\u798F\u836B\u9AD8\u5B98\u52A0\u7984\u4F4D\uFF0C\u516D\u4EB2\u4E30\u7984\u4E50\u5B89\u5EB7\u3002",
    "{xx.dou}": "\u6597\u661F\u9020\u4F5C\u4E3B\u62DB\u8D22\uFF0C\u6587\u6B66\u5B98\u5458\u4F4D\u9F0E\u53F0\uFF0C\u7530\u5B85\u5BB6\u8D22\u5343\u4E07\u8FDB\uFF0C\u575F\u5802\u4FEE\u7B51\u8D35\u5BCC\u6765\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u725B\u9A6C\uFF0C\u65FA\u8695\u7537\u5973\u4E3B\u548C\u8C10\uFF0C\u9047\u6B64\u5409\u5BBF\u6765\u7167\u62A4\uFF0C\u65F6\u652F\u798F\u5E86\u6C38\u65E0\u707E\u3002",
    "{xx.niu}": "\u725B\u661F\u9020\u4F5C\u4E3B\u707E\u5371\uFF0C\u4E5D\u6A2A\u4E09\u707E\u4E0D\u53EF\u63A8\uFF0C\u5BB6\u5B85\u4E0D\u5B89\u4EBA\u53E3\u9000\uFF0C\u7530\u8695\u4E0D\u5229\u4E3B\u4EBA\u8870\uFF0C\u5AC1\u5A36\u5A5A\u59FB\u7686\u81EA\u635F\uFF0C\u91D1\u94F6\u8D22\u8C37\u6E10\u65E0\u4E4B\uFF0C\u82E5\u662F\u5F00\u95E8\u5E76\u653E\u6C34\uFF0C\u725B\u732A\u7F8A\u9A6C\u4EA6\u4F24\u60B2\u3002",
    "{xx.nv}": "\u5973\u661F\u9020\u4F5C\u635F\u5A46\u5A18\uFF0C\u5144\u5F1F\u76F8\u5ACC\u4F3C\u864E\u72FC\uFF0C\u57CB\u846C\u751F\u707E\u9022\u9B3C\u602A\uFF0C\u98A0\u90AA\u75BE\u75C5\u4E3B\u761F\u60F6\uFF0C\u4E3A\u4E8B\u906D\u5B98\u8D22\u5931\u6563\uFF0C\u6CFB\u5229\u7559\u8FDE\u4E0D\u53EF\u5F53\uFF0C\u5F00\u95E8\u653E\u6C34\u7528\u6B64\u65E5\uFF0C\u5168\u5BB6\u8D22\u6563\u4E3B\u79BB\u4E61\u3002",
    "{xx.xu}": "\u865A\u661F\u9020\u4F5C\u4E3B\u707E\u6B83\uFF0C\u7537\u5973\u5B64\u7720\u4E0D\u4E00\u53CC\uFF0C\u5185\u4E71\u98CE\u58F0\u65E0\u793C\u8282\uFF0C\u513F\u5B59\u5AB3\u5987\u4F34\u4EBA\u5E8A\uFF0C\u5F00\u95E8\u653E\u6C34\u906D\u707E\u7978\uFF0C\u864E\u54AC\u86C7\u4F24\u53C8\u5352\u4EA1\uFF0C\u4E09\u4E09\u4E94\u4E94\u8FDE\u5E74\u75C5\uFF0C\u5BB6\u7834\u4EBA\u4EA1\u4E0D\u53EF\u5F53\u3002",
    "{xx.wei}": "\u5371\u661F\u4E0D\u53EF\u9020\u9AD8\u697C\uFF0C\u81EA\u906D\u5211\u540A\u89C1\u8840\u5149\uFF0C\u4E09\u5E74\u5B69\u5B50\u906D\u6C34\u5384\uFF0C\u540E\u751F\u51FA\u5916\u6C38\u4E0D\u8FD8\uFF0C\u57CB\u846C\u82E5\u8FD8\u9022\u6B64\u65E5\uFF0C\u5468\u5E74\u767E\u65E5\u53D6\u9AD8\u5802\uFF0C\u4E09\u5E74\u4E24\u8F7D\u4E00\u60B2\u4F24\uFF0C\u5F00\u95E8\u653E\u6C34\u5230\u5B98\u5802\u3002",
    "{xx.shi}": "\u5BA4\u661F\u4FEE\u9020\u8FDB\u7530\u725B\uFF0C\u513F\u5B59\u4EE3\u4EE3\u8FD1\u738B\u4FAF\uFF0C\u5BB6\u8D35\u8363\u534E\u5929\u4E0A\u81F3\uFF0C\u5BFF\u5982\u5F6D\u7956\u516B\u5343\u79CB\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u8D22\u5E1B\uFF0C\u548C\u5408\u5A5A\u59FB\u751F\u8D35\u513F\uFF0C\u57CB\u846C\u82E5\u80FD\u4F9D\u6B64\u65E5\uFF0C\u95E8\u5EAD\u5174\u65FA\u798F\u65E0\u4F11\u3002",
    "{xx.qiang}": "\u58C1\u661F\u9020\u4F5C\u4E3B\u589E\u8D22\uFF0C\u4E1D\u8695\u5927\u719F\u798F\u6ED4\u5929\uFF0C\u5974\u5A62\u81EA\u6765\u4EBA\u53E3\u8FDB\uFF0C\u5F00\u95E8\u653E\u6C34\u51FA\u82F1\u8D24\uFF0C\u57CB\u846C\u62DB\u8D22\u5B98\u54C1\u8FDB\uFF0C\u5BB6\u4E2D\u8BF8\u4E8B\u4E50\u9676\u7136\uFF0C\u5A5A\u59FB\u5409\u5229\u4E3B\u8D35\u5B50\uFF0C\u65E9\u64AD\u540D\u8A89\u8457\u7956\u97AD\u3002",
    "{xx.kui}": "\u594E\u661F\u9020\u4F5C\u5F97\u796F\u7965\uFF0C\u5BB6\u5185\u8363\u548C\u5927\u5409\u660C\uFF0C\u82E5\u662F\u57CB\u846C\u9634\u5352\u6B7B\uFF0C\u5F53\u5E74\u5B9A\u4E3B\u4E24\u4E09\u4F24\uFF0C\u770B\u770B\u519B\u4EE4\u5211\u4F24\u5230\uFF0C\u91CD\u91CD\u5B98\u4E8B\u4E3B\u761F\u60F6\uFF0C\u5F00\u95E8\u653E\u6C34\u906D\u707E\u7978\uFF0C\u4E09\u5E74\u4E24\u6B21\u635F\u513F\u90CE\u3002",
    "{xx.lou}": "\u5A04\u661F\u4FEE\u9020\u8D77\u95E8\u5EAD\uFF0C\u8D22\u65FA\u5BB6\u548C\u4E8B\u4E8B\u5174\uFF0C\u5916\u8FDB\u94B1\u8D22\u767E\u65E5\u8FDB\uFF0C\u4E00\u5BB6\u5144\u5F1F\u64AD\u9AD8\u540D\uFF0C\u5A5A\u59FB\u8FDB\u76CA\u751F\u8D35\u5B50\uFF0C\u7389\u5E1B\u91D1\u94F6\u7BB1\u6EE1\u76C8\uFF0C\u653E\u6C34\u5F00\u95E8\u7686\u5409\u5229\uFF0C\u7537\u8363\u5973\u8D35\u5BFF\u5EB7\u5B81\u3002",
    "{xx.vei}": "\u80C3\u661F\u9020\u4F5C\u4E8B\u5982\u4F55\uFF0C\u5BB6\u8D35\u8363\u534E\u559C\u6C14\u591A\uFF0C\u57CB\u846C\u8D35\u4E34\u5B98\u7984\u4F4D\uFF0C\u592B\u5987\u9F50\u7709\u6C38\u4FDD\u5EB7\uFF0C\u5A5A\u59FB\u9047\u6B64\u5BB6\u5BCC\u8D35\uFF0C\u4E09\u707E\u4E5D\u7978\u4E0D\u9022\u4ED6\uFF0C\u4ECE\u6B64\u95E8\u524D\u591A\u5409\u5E86\uFF0C\u513F\u5B59\u4EE3\u4EE3\u62DC\u91D1\u9636\u3002",
    "{xx.mao}": "\u6634\u661F\u9020\u4F5C\u8FDB\u7530\u725B\uFF0C\u57CB\u846C\u5B98\u707E\u4E0D\u5F97\u4F11\uFF0C\u91CD\u4E27\u4E8C\u65E5\u4E09\u4EBA\u6B7B\uFF0C\u5C3D\u5356\u7530\u56ED\u4E0D\u8BB0\u589E\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u707E\u7978\uFF0C\u4E09\u5C81\u5B69\u513F\u767D\u4E86\u5934\uFF0C\u5A5A\u59FB\u4E0D\u53EF\u9022\u6B64\u65E5\uFF0C\u6B7B\u522B\u751F\u79BB\u662F\u53EF\u6101\u3002",
    "{xx.bi}": "\u6BD5\u661F\u9020\u4F5C\u4E3B\u5149\u524D\uFF0C\u4E70\u5F97\u7530\u56ED\u6709\u4F59\u94B1\uFF0C\u57CB\u846C\u6B64\u65E5\u6DFB\u5B98\u804C\uFF0C\u7530\u8695\u5927\u719F\u6C38\u4E30\u5E74\uFF0C\u5F00\u95E8\u653E\u6C34\u591A\u5409\u5E86\uFF0C\u5408\u5BB6\u4EBA\u53E3\u5F97\u5B89\u7136\uFF0C\u5A5A\u59FB\u82E5\u5F97\u9022\u6B64\u65E5\uFF0C\u751F\u5F97\u5B69\u513F\u798F\u5BFF\u5168\u3002",
    "{xx.zi}": "\u89DC\u661F\u9020\u4F5C\u6709\u5F92\u5211\uFF0C\u4E09\u5E74\u5FC5\u5B9A\u4E3B\u4F36\u4E01\uFF0C\u57CB\u846C\u5352\u6B7B\u591A\u56E0\u6B64\uFF0C\u53D6\u5B9A\u5BC5\u5E74\u4F7F\u6740\u4EBA\uFF0C\u4E09\u4E27\u4E0D\u6B62\u7686\u7531\u6B64\uFF0C\u4E00\u4EBA\u836F\u6BD2\u4E8C\u4EBA\u8EAB\uFF0C\u5BB6\u95E8\u7530\u5730\u7686\u9000\u8D25\uFF0C\u4ED3\u5E93\u91D1\u94F6\u5316\u4F5C\u5C18\u3002",
    "{xx.can}": "\u53C2\u661F\u9020\u4F5C\u65FA\u4EBA\u5BB6\uFF0C\u6587\u661F\u7167\u8000\u5927\u5149\u534E\uFF0C\u53EA\u56E0\u9020\u4F5C\u7530\u8D22\u65FA\uFF0C\u57CB\u846C\u62DB\u75BE\u54ED\u9EC4\u6C99\uFF0C\u5F00\u95E8\u653E\u6C34\u52A0\u5B98\u804C\uFF0C\u623F\u623F\u5B50\u5B59\u89C1\u7530\u52A0\uFF0C\u5A5A\u59FB\u8BB8\u9041\u906D\u5211\u514B\uFF0C\u7537\u5973\u671D\u5F00\u5E55\u843D\u82B1\u3002",
    "{xx.jing}": "\u4E95\u661F\u9020\u4F5C\u65FA\u8695\u7530\uFF0C\u91D1\u699C\u9898\u540D\u7B2C\u4E00\u5149\uFF0C\u57CB\u846C\u987B\u9632\u60CA\u5352\u6B7B\uFF0C\u72C2\u98A0\u98CE\u75BE\u5165\u9EC4\u6CC9\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u8D22\u5E1B\uFF0C\u725B\u9A6C\u732A\u7F8A\u65FA\u83AB\u8A00\uFF0C\u8D35\u4EBA\u7530\u5858\u6765\u5165\u5B85\uFF0C\u513F\u5B59\u5174\u65FA\u6709\u4F59\u94B1\u3002",
    "{xx.gui}": "\u9B3C\u661F\u8D77\u9020\u5352\u4EBA\u4EA1\uFF0C\u5802\u524D\u4E0D\u89C1\u4E3B\u4EBA\u90CE\uFF0C\u57CB\u846C\u6B64\u65E5\u5B98\u7984\u81F3\uFF0C\u513F\u5B59\u4EE3\u4EE3\u8FD1\u541B\u738B\uFF0C\u5F00\u95E8\u653E\u6C34\u987B\u4F24\u6B7B\uFF0C\u5AC1\u5A36\u592B\u59BB\u4E0D\u4E45\u957F\uFF0C\u4FEE\u571F\u7B51\u5899\u4F24\u4EA7\u5973\uFF0C\u624B\u6276\u53CC\u5973\u6CEA\u6C6A\u6C6A\u3002",
    "{xx.liu}": "\u67F3\u661F\u9020\u4F5C\u4E3B\u906D\u5B98\uFF0C\u663C\u591C\u5077\u95ED\u4E0D\u6682\u5B89\uFF0C\u57CB\u846C\u761F\u60F6\u591A\u75BE\u75C5\uFF0C\u7530\u56ED\u9000\u5C3D\u5B88\u51AC\u5BD2\uFF0C\u5F00\u95E8\u653E\u6C34\u906D\u804B\u778E\uFF0C\u8170\u9A7C\u80CC\u66F2\u4F3C\u5F13\u5F2F\uFF0C\u66F4\u6709\u68D2\u5211\u5B9C\u8C28\u614E\uFF0C\u5987\u4EBA\u968F\u5BA2\u8D70\u76D8\u6853\u3002",
    "{xx.xing}": "\u661F\u5BBF\u65E5\u597D\u9020\u65B0\u623F\uFF0C\u8FDB\u804C\u52A0\u5B98\u8FD1\u5E1D\u738B\uFF0C\u4E0D\u53EF\u57CB\u846C\u5E76\u653E\u6C34\uFF0C\u51F6\u661F\u4E34\u4F4D\u5973\u4EBA\u4EA1\uFF0C\u751F\u79BB\u6B7B\u522B\u65E0\u5FC3\u604B\uFF0C\u8981\u81EA\u5F52\u4F11\u522B\u5AC1\u90CE\uFF0C\u5B54\u5B50\u4E5D\u66F2\u6B8A\u96BE\u5EA6\uFF0C\u653E\u6C34\u5F00\u95E8\u5929\u547D\u4F24\u3002",
    "{xx.zhang}": "\u5F20\u661F\u65E5\u597D\u9020\u9F99\u8F69\uFF0C\u5E74\u5E74\u5E76\u89C1\u8FDB\u5E84\u7530\uFF0C\u57CB\u846C\u4E0D\u4E45\u5347\u5B98\u804C\uFF0C\u4EE3\u4EE3\u4E3A\u5B98\u8FD1\u5E1D\u524D\uFF0C\u5F00\u95E8\u653E\u6C34\u62DB\u8D22\u5E1B\uFF0C\u5A5A\u59FB\u548C\u5408\u798F\u7EF5\u7EF5\uFF0C\u7530\u8695\u4EBA\u6EE1\u4ED3\u5E93\u6EE1\uFF0C\u767E\u822C\u987A\u610F\u81EA\u5B89\u7136\u3002",
    "{xx.yi}": "\u7FFC\u661F\u4E0D\u5229\u67B6\u9AD8\u5802\uFF0C\u4E09\u5E74\u4E8C\u8F7D\u89C1\u761F\u60F6\uFF0C\u57CB\u846C\u82E5\u8FD8\u9022\u6B64\u65E5\uFF0C\u5B50\u5B59\u5FC5\u5B9A\u8D70\u4ED6\u4E61\uFF0C\u5A5A\u59FB\u6B64\u65E5\u4E0D\u5B9C\u5229\uFF0C\u5F52\u5BB6\u5B9A\u662F\u4E0D\u76F8\u5F53\uFF0C\u5F00\u95E8\u653E\u6C34\u5BB6\u987B\u7834\uFF0C\u5C11\u5973\u604B\u82B1\u8D2A\u5916\u90CE\u3002",
    "{xx.zhen}": "\u8F78\u661F\u4E34\u6C34\u9020\u9F99\u5BAB\uFF0C\u4EE3\u4EE3\u4E3A\u5B98\u53D7\u7687\u5C01\uFF0C\u5BCC\u8D35\u8363\u534E\u589E\u5BFF\u7984\uFF0C\u5E93\u6EE1\u4ED3\u76C8\u81EA\u660C\u9686\uFF0C\u57CB\u846C\u6587\u660C\u6765\u7167\u52A9\uFF0C\u5B85\u820D\u5B89\u5B81\u4E0D\u89C1\u51F6\uFF0C\u66F4\u6709\u4E3A\u5B98\u6CBE\u5E1D\u5BA0\uFF0C\u5A5A\u59FB\u9F99\u5B50\u5165\u9F99\u5BAB\u3002"
  };
  LunarUtil.ZHENG = {
    "{xx.jiao}": "{wx.mu}",
    "{xx.jing}": "{wx.mu}",
    "{xx.kui}": "{wx.mu}",
    "{xx.dou}": "{wx.mu}",
    "{xx.kang}": "{wx.jin}",
    "{xx.gui}": "{wx.jin}",
    "{xx.lou}": "{wx.jin}",
    "{xx.niu}": "{wx.jin}",
    "{xx.di}": "{wx.tu}",
    "{xx.liu}": "{wx.tu}",
    "{xx.vei}": "{wx.tu}",
    "{xx.nv}": "{wx.tu}",
    "{xx.fang}": "{wx.ri}",
    "{xx.xing}": "{wx.ri}",
    "{xx.mao}": "{wx.ri}",
    "{xx.xu}": "{wx.ri}",
    "{xx.xin}": "{wx.yue}",
    "{xx.zhang}": "{wx.yue}",
    "{xx.bi}": "{wx.yue}",
    "{xx.wei}": "{wx.yue}",
    "{xx.tail}": "{wx.huo}",
    "{xx.yi}": "{wx.huo}",
    "{xx.zi}": "{wx.huo}",
    "{xx.shi}": "{wx.huo}",
    "{xx.ji}": "{wx.shui}",
    "{xx.zhen}": "{wx.shui}",
    "{xx.can}": "{wx.shui}",
    "{xx.qiang}": "{wx.shui}"
  };
  LunarUtil.ANIMAL = {
    "{xx.jiao}": "{dw.jiao}",
    "{xx.dou}": "{dw.xie}",
    "{xx.kui}": "{dw.lang}",
    "{xx.jing}": "{dw.han}",
    "{xx.kang}": "{dw.long}",
    "{xx.niu}": "{dw.niu}",
    "{xx.lou}": "{dw.gou}",
    "{xx.gui}": "{dw.yang}",
    "{xx.nv}": "{dw.fu}",
    "{xx.di}": "{dw.he}",
    "{xx.vei}": "{dw.zhi}",
    "{xx.liu}": "{dw.zhang}",
    "{xx.fang}": "{dw.tu}",
    "{xx.xu}": "{dw.shu}",
    "{xx.mao}": "{dw.ji}",
    "{xx.xing}": "{dw.ma}",
    "{xx.xin}": "{dw.huLi}",
    "{xx.wei}": "{dw.yan}",
    "{xx.bi}": "{dw.wu}",
    "{xx.zhang}": "{dw.lu}",
    "{xx.tail}": "{dw.hu}",
    "{xx.shi}": "{dw.zhu}",
    "{xx.zi}": "{dw.hou}",
    "{xx.yi}": "{dw.she}",
    "{xx.ji}": "{dw.bao}",
    "{xx.qiang}": "{dw.xu}",
    "{xx.can}": "{dw.yuan}",
    "{xx.zhen}": "{dw.yin}"
  };
  LunarUtil.GONG = {
    "{xx.jiao}": "{ps.dong}",
    "{xx.jing}": "{ps.nan}",
    "{xx.kui}": "{ps.xi}",
    "{xx.dou}": "{ps.bei}",
    "{xx.kang}": "{ps.dong}",
    "{xx.gui}": "{ps.nan}",
    "{xx.lou}": "{ps.xi}",
    "{xx.niu}": "{ps.bei}",
    "{xx.di}": "{ps.dong}",
    "{xx.liu}": "{ps.nan}",
    "{xx.vei}": "{ps.xi}",
    "{xx.nv}": "{ps.bei}",
    "{xx.fang}": "{ps.dong}",
    "{xx.xing}": "{ps.nan}",
    "{xx.mao}": "{ps.xi}",
    "{xx.xu}": "{ps.bei}",
    "{xx.xin}": "{ps.dong}",
    "{xx.zhang}": "{ps.nan}",
    "{xx.bi}": "{ps.xi}",
    "{xx.wei}": "{ps.bei}",
    "{xx.tail}": "{ps.dong}",
    "{xx.yi}": "{ps.nan}",
    "{xx.zi}": "{ps.xi}",
    "{xx.shi}": "{ps.bei}",
    "{xx.ji}": "{ps.dong}",
    "{xx.zhen}": "{ps.nan}",
    "{xx.can}": "{ps.xi}",
    "{xx.qiang}": "{ps.bei}"
  };
  LunarUtil.SHOU = {
    "{ps.dong}": "{sn.qingLong}",
    "{ps.nan}": "{sn.zhuQue}",
    "{ps.xi}": "{sn.baiHu}",
    "{ps.bei}": "{sn.xuanWu}"
  };
  LunarUtil.FESTIVAL = {
    "1-1": "{jr.chunJie}",
    "1-15": "{jr.yuanXiao}",
    "2-2": "{jr.longTou}",
    "5-5": "{jr.duanWu}",
    "7-7": "{jr.qiXi}",
    "8-15": "{jr.zhongQiu}",
    "9-9": "{jr.chongYang}",
    "12-8": "{jr.laBa}"
  };
  LunarUtil.OTHER_FESTIVAL = {
    "1-4": ["\u63A5\u795E\u65E5"],
    "1-5": ["\u9694\u5F00\u65E5"],
    "1-7": ["\u4EBA\u65E5"],
    "1-8": ["\u8C37\u65E5", "\u987A\u661F\u8282"],
    "1-9": ["\u5929\u65E5"],
    "1-10": ["\u5730\u65E5"],
    "1-20": ["\u5929\u7A7F\u8282"],
    "1-25": ["\u586B\u4ED3\u8282"],
    "1-30": ["\u6B63\u6708\u6666"],
    "2-1": ["\u4E2D\u548C\u8282"],
    "2-2": ["\u793E\u65E5\u8282"],
    "3-3": ["\u4E0A\u5DF3\u8282"],
    "5-20": ["\u5206\u9F99\u8282"],
    "5-25": ["\u4F1A\u9F99\u8282"],
    "6-6": ["\u5929\u8D36\u8282"],
    "6-24": ["\u89C2\u83B2\u8282"],
    "6-25": ["\u4E94\u8C37\u6BCD\u8282"],
    "7-15": ["\u4E2D\u5143\u8282"],
    "7-22": ["\u8D22\u795E\u8282"],
    "7-29": ["\u5730\u85CF\u8282"],
    "8-1": ["\u5929\u7078\u65E5"],
    "10-1": ["\u5BD2\u8863\u8282"],
    "10-10": ["\u5341\u6210\u8282"],
    "10-15": ["\u4E0B\u5143\u8282"],
    "12-7": ["\u9A71\u50A9\u65E5"],
    "12-16": ["\u5C3E\u7259"],
    "12-24": ["\u796D\u7076\u65E5"]
  };
  LunarUtil.CHONG = ["{dz.wu}", "{dz.wei}", "{dz.shen}", "{dz.you}", "{dz.xu}", "{dz.hai}", "{dz.zi}", "{dz.chou}", "{dz.yin}", "{dz.mao}", "{dz.chen}", "{dz.si}"];
  LunarUtil.CHONG_GAN = ["{tg.wu}", "{tg.ji}", "{tg.geng}", "{tg.xin}", "{tg.ren}", "{tg.gui}", "{tg.jia}", "{tg.yi}", "{tg.bing}", "{tg.ding}"];
  LunarUtil.CHONG_GAN_TIE = ["{tg.ji}", "{tg.wu}", "{tg.xin}", "{tg.geng}", "{tg.gui}", "{tg.ren}", "{tg.yi}", "{tg.jia}", "{tg.ding}", "{tg.bing}"];
  LunarUtil.CHONG_GAN_4 = ["{tg.geng}", "{tg.xin}", "{tg.ren}", "{tg.gui}", "", "", "{tg.jia}", "{tg.yi}", "{tg.bing}", "{tg.ding}"];
  LunarUtil.HE_GAN_5 = ["{tg.ji}", "{tg.geng}", "{tg.xin}", "{tg.ren}", "{tg.gui}", "{tg.jia}", "{tg.yi}", "{tg.bing}", "{tg.ding}", "{tg.wu}"];
  LunarUtil.HE_ZHI_6 = ["{dz.chou}", "{dz.zi}", "{dz.hai}", "{dz.xu}", "{dz.you}", "{dz.shen}", "{dz.wei}", "{dz.wu}", "{dz.si}", "{dz.chen}", "{dz.mao}", "{dz.yin}"];
  LunarUtil.SHA = {
    "{dz.zi}": "{ps.nan}",
    "{dz.chou}": "{ps.dong}",
    "{dz.yin}": "{ps.bei}",
    "{dz.mao}": "{ps.xi}",
    "{dz.chen}": "{ps.nan}",
    "{dz.si}": "{ps.dong}",
    "{dz.wu}": "{ps.bei}",
    "{dz.wei}": "{ps.xi}",
    "{dz.shen}": "{ps.nan}",
    "{dz.you}": "{ps.dong}",
    "{dz.xu}": "{ps.bei}",
    "{dz.hai}": "{ps.xi}"
  };
  LunarUtil.POSITION_DESC = {
    "{bg.kan}": "{ps.zhengBei}",
    "{bg.gen}": "{ps.dongBei}",
    "{bg.zhen}": "{ps.zhengDong}",
    "{bg.xun}": "{ps.dongNan}",
    "{bg.li}": "{ps.zhengNan}",
    "{bg.kun}": "{ps.xiNan}",
    "{bg.dui}": "{ps.zhengXi}",
    "{bg.qian}": "{ps.xiBei}",
    "{ps.center}": "{ps.zhong}"
  };
  LunarUtil.NAYIN = {
    "{jz.jiaZi}": "{ny.haiZhong}{wx.jin}",
    "{jz.jiaWu}": "{ny.shaZhong}{wx.jin}",
    "{jz.bingYin}": "{ny.luZhong}{wx.huo}",
    "{jz.bingShen}": "{ny.shanXia}{wx.huo}",
    "{jz.wuChen}": "{ny.daLin}{wx.mu}",
    "{jz.wuXu}": "{ny.pingDi}{wx.mu}",
    "{jz.gengWu}": "{ny.luPang}{wx.tu}",
    "{jz.gengZi}": "{ny.biShang}{wx.tu}",
    "{jz.renShen}": "{ny.jianFeng}{wx.jin}",
    "{jz.renYin}": "{ny.jinBo}{wx.jin}",
    "{jz.jiaXu}": "{ny.shanTou}{wx.huo}",
    "{jz.jiaChen}": "{ny.fuDeng}{wx.huo}",
    "{jz.bingZi}": "{ny.jianXia}{wx.shui}",
    "{jz.bingWu}": "{ny.tianHe}{wx.shui}",
    "{jz.wuYin}": "{ny.chengTou}{wx.tu}",
    "{jz.wuShen}": "{ny.daYi}{wx.tu}",
    "{jz.gengChen}": "{ny.baiLa}{wx.jin}",
    "{jz.gengXu}": "{ny.chaiChuan}{wx.jin}",
    "{jz.renWu}": "{ny.yangLiu}{wx.mu}",
    "{jz.renZi}": "{ny.sangZhe}{wx.mu}",
    "{jz.jiaShen}": "{ny.quanZhong}{wx.shui}",
    "{jz.jiaYin}": "{ny.daXi}{wx.shui}",
    "{jz.bingXu}": "{ny.wuShang}{wx.tu}",
    "{jz.bingChen}": "{ny.shaZhong}{wx.tu}",
    "{jz.wuZi}": "{ny.piLi}{wx.huo}",
    "{jz.wuWu}": "{ny.tianShang}{wx.huo}",
    "{jz.gengYin}": "{ny.songBo}{wx.mu}",
    "{jz.gengShen}": "{ny.shiLiu}{wx.mu}",
    "{jz.renChen}": "{ny.changLiu}{wx.shui}",
    "{jz.renXu}": "{ny.daHai}{wx.shui}",
    "{jz.yiChou}": "{ny.haiZhong}{wx.jin}",
    "{jz.yiWei}": "{ny.shaZhong}{wx.jin}",
    "{jz.dingMao}": "{ny.luZhong}{wx.huo}",
    "{jz.dingYou}": "{ny.shanXia}{wx.huo}",
    "{jz.jiSi}": "{ny.daLin}{wx.mu}",
    "{jz.jiHai}": "{ny.pingDi}{wx.mu}",
    "{jz.xinWei}": "{ny.luPang}{wx.tu}",
    "{jz.xinChou}": "{ny.biShang}{wx.tu}",
    "{jz.guiYou}": "{ny.jianFeng}{wx.jin}",
    "{jz.guiMao}": "{ny.jinBo}{wx.jin}",
    "{jz.yiHai}": "{ny.shanTou}{wx.huo}",
    "{jz.yiSi}": "{ny.fuDeng}{wx.huo}",
    "{jz.dingChou}": "{ny.jianXia}{wx.shui}",
    "{jz.dingWei}": "{ny.tianHe}{wx.shui}",
    "{jz.jiMao}": "{ny.chengTou}{wx.tu}",
    "{jz.jiYou}": "{ny.daYi}{wx.tu}",
    "{jz.xinSi}": "{ny.baiLa}{wx.jin}",
    "{jz.xinHai}": "{ny.chaiChuan}{wx.jin}",
    "{jz.guiWei}": "{ny.yangLiu}{wx.mu}",
    "{jz.guiChou}": "{ny.sangZhe}{wx.mu}",
    "{jz.yiYou}": "{ny.quanZhong}{wx.shui}",
    "{jz.yiMao}": "{ny.daXi}{wx.shui}",
    "{jz.dingHai}": "{ny.wuShang}{wx.tu}",
    "{jz.dingSi}": "{ny.shaZhong}{wx.tu}",
    "{jz.jiChou}": "{ny.piLi}{wx.huo}",
    "{jz.jiWei}": "{ny.tianShang}{wx.huo}",
    "{jz.xinMao}": "{ny.songBo}{wx.mu}",
    "{jz.xinYou}": "{ny.shiLiu}{wx.mu}",
    "{jz.guiSi}": "{ny.changLiu}{wx.shui}",
    "{jz.guiHai}": "{ny.daHai}{wx.shui}"
  };
  LunarUtil.WU_XING_GAN = {
    "{tg.jia}": "{wx.mu}",
    "{tg.yi}": "{wx.mu}",
    "{tg.bing}": "{wx.huo}",
    "{tg.ding}": "{wx.huo}",
    "{tg.wu}": "{wx.tu}",
    "{tg.ji}": "{wx.tu}",
    "{tg.geng}": "{wx.jin}",
    "{tg.xin}": "{wx.jin}",
    "{tg.ren}": "{wx.shui}",
    "{tg.gui}": "{wx.shui}"
  };
  LunarUtil.WU_XING_ZHI = {
    "{dz.yin}": "{wx.mu}",
    "{dz.mao}": "{wx.mu}",
    "{dz.si}": "{wx.huo}",
    "{dz.wu}": "{wx.huo}",
    "{dz.chen}": "{wx.tu}",
    "{dz.chou}": "{wx.tu}",
    "{dz.xu}": "{wx.tu}",
    "{dz.wei}": "{wx.tu}",
    "{dz.shen}": "{wx.jin}",
    "{dz.you}": "{wx.jin}",
    "{dz.hai}": "{wx.shui}",
    "{dz.zi}": "{wx.shui}"
  };
  LunarUtil.SHI_SHEN = {
    "{tg.jia}{tg.jia}": "{ss.biJian}",
    "{tg.jia}{tg.yi}": "{ss.jieCai}",
    "{tg.jia}{tg.bing}": "{ss.shiShen}",
    "{tg.jia}{tg.ding}": "{ss.shangGuan}",
    "{tg.jia}{tg.wu}": "{ss.pianCai}",
    "{tg.jia}{tg.ji}": "{ss.zhengCai}",
    "{tg.jia}{tg.geng}": "{ss.qiSha}",
    "{tg.jia}{tg.xin}": "{ss.zhengGuan}",
    "{tg.jia}{tg.ren}": "{ss.pianYin}",
    "{tg.jia}{tg.gui}": "{ss.zhengYin}",
    "{tg.yi}{tg.yi}": "{ss.biJian}",
    "{tg.yi}{tg.jia}": "{ss.jieCai}",
    "{tg.yi}{tg.ding}": "{ss.shiShen}",
    "{tg.yi}{tg.bing}": "{ss.shangGuan}",
    "{tg.yi}{tg.ji}": "{ss.pianCai}",
    "{tg.yi}{tg.wu}": "{ss.zhengCai}",
    "{tg.yi}{tg.xin}": "{ss.qiSha}",
    "{tg.yi}{tg.geng}": "{ss.zhengGuan}",
    "{tg.yi}{tg.gui}": "{ss.pianYin}",
    "{tg.yi}{tg.ren}": "{ss.zhengYin}",
    "{tg.bing}{tg.bing}": "{ss.biJian}",
    "{tg.bing}{tg.ding}": "{ss.jieCai}",
    "{tg.bing}{tg.wu}": "{ss.shiShen}",
    "{tg.bing}{tg.ji}": "{ss.shangGuan}",
    "{tg.bing}{tg.geng}": "{ss.pianCai}",
    "{tg.bing}{tg.xin}": "{ss.zhengCai}",
    "{tg.bing}{tg.ren}": "{ss.qiSha}",
    "{tg.bing}{tg.gui}": "{ss.zhengGuan}",
    "{tg.bing}{tg.jia}": "{ss.pianYin}",
    "{tg.bing}{tg.yi}": "{ss.zhengYin}",
    "{tg.ding}{tg.ding}": "{ss.biJian}",
    "{tg.ding}{tg.bing}": "{ss.jieCai}",
    "{tg.ding}{tg.ji}": "{ss.shiShen}",
    "{tg.ding}{tg.wu}": "{ss.shangGuan}",
    "{tg.ding}{tg.xin}": "{ss.pianCai}",
    "{tg.ding}{tg.geng}": "{ss.zhengCai}",
    "{tg.ding}{tg.gui}": "{ss.qiSha}",
    "{tg.ding}{tg.ren}": "{ss.zhengGuan}",
    "{tg.ding}{tg.yi}": "{ss.pianYin}",
    "{tg.ding}{tg.jia}": "{ss.zhengYin}",
    "{tg.wu}{tg.wu}": "{ss.biJian}",
    "{tg.wu}{tg.ji}": "{ss.jieCai}",
    "{tg.wu}{tg.geng}": "{ss.shiShen}",
    "{tg.wu}{tg.xin}": "{ss.shangGuan}",
    "{tg.wu}{tg.ren}": "{ss.pianCai}",
    "{tg.wu}{tg.gui}": "{ss.zhengCai}",
    "{tg.wu}{tg.jia}": "{ss.qiSha}",
    "{tg.wu}{tg.yi}": "{ss.zhengGuan}",
    "{tg.wu}{tg.bing}": "{ss.pianYin}",
    "{tg.wu}{tg.ding}": "{ss.zhengYin}",
    "{tg.ji}{tg.ji}": "{ss.biJian}",
    "{tg.ji}{tg.wu}": "{ss.jieCai}",
    "{tg.ji}{tg.xin}": "{ss.shiShen}",
    "{tg.ji}{tg.geng}": "{ss.shangGuan}",
    "{tg.ji}{tg.gui}": "{ss.pianCai}",
    "{tg.ji}{tg.ren}": "{ss.zhengCai}",
    "{tg.ji}{tg.yi}": "{ss.qiSha}",
    "{tg.ji}{tg.jia}": "{ss.zhengGuan}",
    "{tg.ji}{tg.ding}": "{ss.pianYin}",
    "{tg.ji}{tg.bing}": "{ss.zhengYin}",
    "{tg.geng}{tg.geng}": "{ss.biJian}",
    "{tg.geng}{tg.xin}": "{ss.jieCai}",
    "{tg.geng}{tg.ren}": "{ss.shiShen}",
    "{tg.geng}{tg.gui}": "{ss.shangGuan}",
    "{tg.geng}{tg.jia}": "{ss.pianCai}",
    "{tg.geng}{tg.yi}": "{ss.zhengCai}",
    "{tg.geng}{tg.bing}": "{ss.qiSha}",
    "{tg.geng}{tg.ding}": "{ss.zhengGuan}",
    "{tg.geng}{tg.wu}": "{ss.pianYin}",
    "{tg.geng}{tg.ji}": "{ss.zhengYin}",
    "{tg.xin}{tg.xin}": "{ss.biJian}",
    "{tg.xin}{tg.geng}": "{ss.jieCai}",
    "{tg.xin}{tg.gui}": "{ss.shiShen}",
    "{tg.xin}{tg.ren}": "{ss.shangGuan}",
    "{tg.xin}{tg.yi}": "{ss.pianCai}",
    "{tg.xin}{tg.jia}": "{ss.zhengCai}",
    "{tg.xin}{tg.ding}": "{ss.qiSha}",
    "{tg.xin}{tg.bing}": "{ss.zhengGuan}",
    "{tg.xin}{tg.ji}": "{ss.pianYin}",
    "{tg.xin}{tg.wu}": "{ss.zhengYin}",
    "{tg.ren}{tg.ren}": "{ss.biJian}",
    "{tg.ren}{tg.gui}": "{ss.jieCai}",
    "{tg.ren}{tg.jia}": "{ss.shiShen}",
    "{tg.ren}{tg.yi}": "{ss.shangGuan}",
    "{tg.ren}{tg.bing}": "{ss.pianCai}",
    "{tg.ren}{tg.ding}": "{ss.zhengCai}",
    "{tg.ren}{tg.wu}": "{ss.qiSha}",
    "{tg.ren}{tg.ji}": "{ss.zhengGuan}",
    "{tg.ren}{tg.geng}": "{ss.pianYin}",
    "{tg.ren}{tg.xin}": "{ss.zhengYin}",
    "{tg.gui}{tg.gui}": "{ss.biJian}",
    "{tg.gui}{tg.ren}": "{ss.jieCai}",
    "{tg.gui}{tg.yi}": "{ss.shiShen}",
    "{tg.gui}{tg.jia}": "{ss.shangGuan}",
    "{tg.gui}{tg.ding}": "{ss.pianCai}",
    "{tg.gui}{tg.bing}": "{ss.zhengCai}",
    "{tg.gui}{tg.ji}": "{ss.qiSha}",
    "{tg.gui}{tg.wu}": "{ss.zhengGuan}",
    "{tg.gui}{tg.xin}": "{ss.pianYin}",
    "{tg.gui}{tg.geng}": "{ss.zhengYin}"
  };
  LunarUtil.ZHI_HIDE_GAN = {
    "{dz.zi}": ["{tg.gui}"],
    "{dz.chou}": ["{tg.ji}", "{tg.gui}", "{tg.xin}"],
    "{dz.yin}": ["{tg.jia}", "{tg.bing}", "{tg.wu}"],
    "{dz.mao}": ["{tg.yi}"],
    "{dz.chen}": ["{tg.wu}", "{tg.yi}", "{tg.gui}"],
    "{dz.si}": ["{tg.bing}", "{tg.geng}", "{tg.wu}"],
    "{dz.wu}": ["{tg.ding}", "{tg.ji}"],
    "{dz.wei}": ["{tg.ji}", "{tg.ding}", "{tg.yi}"],
    "{dz.shen}": ["{tg.geng}", "{tg.ren}", "{tg.wu}"],
    "{dz.you}": ["{tg.xin}"],
    "{dz.xu}": ["{tg.wu}", "{tg.xin}", "{tg.ding}"],
    "{dz.hai}": ["{tg.ren}", "{tg.jia}"]
  };
  LunarUtil.YI_JI = [
    "{yj.jiSi}",
    "{yj.qiFu}",
    "{yj.qiuSi}",
    "{yj.kaiGuang}",
    "{yj.suHui}",
    "{yj.qiJiao}",
    "{yj.zhaiJiao}",
    "{yj.muYu}",
    "{yj.chouShen}",
    "{yj.zaoMiao}",
    "{yj.siZhao}",
    "{yj.fenXiang}",
    "{yj.xieTu}",
    "{yj.chuHuo}",
    "{yj.diaoKe}",
    "{yj.jiaQu}",
    "{yj.DingHun}",
    "{yj.naCai}",
    "{yj.wenMing}",
    "{yj.naXu}",
    "{yj.guiNing}",
    "{yj.anChuang}",
    "{yj.heZhang}",
    "{yj.guanJi}",
    "{yj.dingMeng}",
    "{yj.jinRenKou}",
    "{yj.caiYi}",
    "{yj.wanMian}",
    "{yj.kaiRong}",
    "{yj.xiuFen}",
    "{yj.qiZuan}",
    "{yj.poTu}",
    "{yj.anZang}",
    "{yj.liBei}",
    "{yj.chengFu}",
    "{yj.chuFu}",
    "{yj.kaiShengFen}",
    "{yj.heShouMu}",
    "{yj.ruLian}",
    "{yj.yiJiu}",
    "{yj.puDu}",
    "{yj.ruZhai}",
    "{yj.anXiang}",
    "{yj.anMen}",
    "{yj.xiuZao}",
    "{yj.qiJi}",
    "{yj.dongTu}",
    "{yj.shangLiang}",
    "{yj.shuZhu}",
    "{yj.kaiJing}",
    "{yj.zuoBei}",
    "{yj.chaiXie}",
    "{yj.poWu}",
    "{yj.huaiYuan}",
    "{yj.buYuan}",
    "{yj.faMuZuoLiang}",
    "{yj.zuoZhao}",
    "{yj.jieChu}",
    "{yj.kaiZhuYan}",
    "{yj.chuanPing}",
    "{yj.gaiWuHeJi}",
    "{yj.kaiCe}",
    "{yj.zaoCang}",
    "{yj.saiXue}",
    "{yj.pingZhi}",
    "{yj.zaoQiao}",
    "{yj.zuoCe}",
    "{yj.zhuDi}",
    "{yj.kaiChi}",
    "{yj.faMu}",
    "{yj.kaiQu}",
    "{yj.jueJing}",
    "{yj.saoShe}",
    "{yj.fangShui}",
    "{yj.zaoWu}",
    "{yj.heJi}",
    "{yj.zaoChuChou}",
    "{yj.xiuMen}",
    "{yj.dingSang}",
    "{yj.zuoLiang}",
    "{yj.xiuShi}",
    "{yj.jiaMa}",
    "{yj.kaiShi}",
    "{yj.guaBian}",
    "{yj.naChai}",
    "{yj.qiuCai}",
    "{yj.kaiCang}",
    "{yj.maiChe}",
    "{yj.zhiChan}",
    "{yj.guYong}",
    "{yj.chuHuoCai}",
    "{yj.anJiXie}",
    "{yj.zaoCheQi}",
    "{yj.jingLuo}",
    "{yj.yunNiang}",
    "{yj.zuoRan}",
    "{yj.guZhu}",
    "{yj.zaoChuan}",
    "{yj.geMi}",
    "{yj.zaiZhong}",
    "{yj.quYu}",
    "{yj.jieWang}",
    "{yj.muYang}",
    "{yj.anDuiWei}",
    "{yj.xiYi}",
    "{yj.ruXue}",
    "{yj.liFa}",
    "{yj.tanBing}",
    "{yj.jianGui}",
    "{yj.chengChuan}",
    "{yj.duShui}",
    "{yj.zhenJiu}",
    "{yj.chuXing}",
    "{yj.yiXi}",
    "{yj.fenJu}",
    "{yj.TiTou}",
    "{yj.zhengShou}",
    "{yj.naChu}",
    "{yj.buZhuo}",
    "{yj.tianLie}",
    "{yj.jiaoNiuMa}",
    "{yj.huiQinYou}",
    "{yj.fuRen}",
    "{yj.qiuYi}",
    "{yj.zhiBing}",
    "{yj.ciSong}",
    "{yj.qiJiDongTu}",
    "{yj.poWuHuaiYuan}",
    "{yj.gaiWu}",
    "{yj.zaoCangKu}",
    "{yj.liQuanJiaoYi}",
    "{yj.jiaoYi}",
    "{yj.liQuan}",
    "{yj.anJi}",
    "{yj.huiYou}",
    "{yj.qiuYiLiaoBing}",
    "{yj.zhuShi}",
    "{yj.yuShi}",
    "{yj.xingSang}",
    "{yj.duanYi}",
    "{yj.guiXiu}",
    "{s.none}"
  ];
  LunarUtil.DAY_YI_JI = "30=192531010D:838454151A4C200C1E23221D212726,030F522E1F00=2430000C18:8319000776262322200C1E1D,06292C2E1F04=32020E1A26:7917155B0001025D,0F522E38201D=162E3A0A22:790F181113332C2E2D302F1554,7001203810=0E1A263202:79026A17657603,522E201F05=0D19250131:7911192C2E302F00030401060F1571292A75,707C20522F=0C18243000:4F2C2E2B383F443D433663,0F01478A20151D=0E1A320226:3840,0001202B892F=14202C3808:3807504089,8829=0E1A263202:383940,6370018A75202B454F6605=32020E1A26:38394089,0001202B22=16223A0A2E:384C,8A2020=2B3707131F:2C2E5B000739337C38802D44484C2425201F1E272621,5229701535=121E2A3606:2C2E2D2B156343364C,0F4729710D708A20036A1904=0D19250131:5040262789,0F7129033B=202C380814:5040000738,0F7D7C584F012063452B35=1A2632020E:50400089,8813=1A2632020E:69687011180F791966762627201E,0352292E8034=182430000C:291503000D332E53261F2075,0F5238584F450B=000C182430:297170192C2E2D2F2B3E363F4C,0F521563200103470B=131F2B3707:297115030102195283840D332C2E,0F1F5863201D8A02=222E3A0A16:261F1E20232289,52290058363F32=16222E3A0A:261F201E232289,8D39=0D19310125:262322271E201D21,52450F4F09=0D19253101:262322271E202189,1F4526=16222E3A0A:262322271F1E20,712906=0F1B273303:17262322274050,80387C6B2C=0915212D39:1707702C2E71291F20,0F52000106111D15=16222E3A0A:170007386A7448363F261F1E,030F79636F2026=030F1B2733:1784832C2E5B26201F,0F010D2913=182430000C:175447440D15838477656A49,2B2E1F8A202228=101C283404:70504C7889,8803=0D19250131:700F181126151E20001A7919,8D2F=0915212D39:705283845B0D2F71,0F202E4106=3606121E2A:70786289,06802E1F23=1824000C30:70076A363F,292017=202C380814:700718111A302F717566,0F2B2E2026=3B0B17232F:70545283842E71291A7933192A5D5A5040,090C384F45208A1D6B38=212D390915:7039170F45513A2C2E7129242526271F201D,00010352153A=15212D3909:703911170E2C2E2D2F4B15712952633D,092B8A2027=010D192531:702D155483840F63262720,53292F017D4F38442B2E1F4717=16222E3A0A:705C4C39171A4F0E7971295B5248,0F2E1F1D37=1A2632020E:2E260F27201F,523815292F1A22=0E1A260232:64262322271F2021,0F2F293822=2F3B0B1723:161A0F1526271F4C,586103473818=2430000C18:161A7889,292E1F0F386131=17232F3B0B:04795B3F651A5D,0F5201062016=14202C3808:04170F79195D1A637566363F76,01522E8A2039=132B37071F:0470170F191A134C8384662426232227201E,8D08=0D19253101:040370181123220F1326271E2021,29153B=0D19310125:040307177938494C,0F26207017=0E2632021A:0403010218111A17332C2E2D2B15713E6575,45382064291D=142C380820:04033918110F0D2C2E7129332D2B72528384547566,8D1C=1830000C24:040318111A17332C15290D200C7A,4745063835=0F2733031B:040318111A16175B795452848315302F6563395D,387029202E=14202C3808:04031975363F6366,0F5401202C5283842E2F1E=0E1A320226:0403080618111A16332E2F152A09537919702C5445490D75072B,8063203820=182430000C:04067033392C7161262322271E1D210C,8D2F=101C283404:3F4889,881C=2733030F1B:3F74397677658988,0F3847201D=293505111D:3F8B657789,0F2029702E7D35=111D293505:3F8B6589,1F200A=020E1A2632:3F656477,0F2B71292005=111D290535:3F6589,8810=0F1B273303:3F88,2B38200F1C=293505111D:0F83843D363F776424,15462F2C520329712A=0F1B273303:0F17795B54838458,52807C3811=121E2A3606:0F172C2E387129363F7566512D4E4461,01034752203A=172F3B0B23:0F171511793F76584C,0347200C1D20=2D39091521:0F175B3975660745514F2B4825201E211D,010352292E2E=0F1B273303:0F170070792C2E261F,040341232228=05111D2935:0F1700707129385C363F3D1F1E232226,80412B202F14=14202C3808:0F17000728705448757A,522E1F15562F05=30000C1824:0F17000102061979454F3A15477677,241F8A2021=2F3B0B1723:0F17000102060370392E52838453331F,452F2C266A79292B203810=0C18243000:0F170001020E032A70692C2E302F802D2B0D7129474C201F2322,5211183809615D34=1A2632020E:0F171170792F5B1566770001032C2B802D,29387C207134=14202C3808:0F0D33000103452E528384297115752620,63386F7014=15212D3909:0F7045332C2E71201F1D21,4701155229530327=101C283404:0F70161715232238838426271F20,7D035219=121E2A3606:0F705B0004037C5D15653F1F26,522B473809=131F2B0737:0F705215261E20,012E1F25=182430000C:0F707B7C00012F75,52201B=2531010D19:0F706A151E201D528384544466,47010C2E292F2C3820=14202C3808:0F707500261E20,382E1F05=3606121E2A:0F161A17452F0D33712C2E2B5443633F,150170208A0327=0E1A263202:0F150370002E0D3979528384532971331F1E20,477D0D=06121E2A36:0F5B8370000102060403161A494447,386A418A201A=17232F3B0B:0F03700D332C2E2971152F52838463,01004547380C26=101C283404:0F03700D33195284835329711563,01260038206B0E=131F2B3707:0F03706A4F0D332C528384532E29711563,4500750F=131F2B3707:0F0370010239332E2C19528384532971156375262720,8D18=17232F3B0B:0F0370390D332C192E2971637547202322,581528=0E1A263202:0F0302791566046F,29710D722A38528384202E4530=0E1A263202:0F030102392E15634447001F1E,293845200D707538=1E2A360612:0F0300017039712952542D2C302F80380D2A363F3349483E616320,1118150C1F2E20=33030F1B27:0F03000102700D29713963451F0C20,528338542F15806128=121E2A3606:0F030001027039452971150D332C2F6327,2052838403=2C38081420:0F030001022A0D3945297115528384637020,476A382E1F4426=010D192531:0F03390D332C1929711563261D2E2322,382000521118750C706B15=131F2B3707:0F033915666A52261E272048,382E2F6329712C0114=0D19253101:0F52838403700D332C29712E1F27201E2322,1545017505=131F2B3707:0F528400012E7129,092026=3707131F2B:0F528471295B795D2B155333565A446375661F201E272621,00016B0C4113=14202C3808:0F280001363F8B4326232220,2E1F47032F7D35=16222E3A0A:0F0211195465756679,2F384570202B6A10=15212D3909:0F0102700D332C2E2F0319528384531529716345261F2322,8D32=101C283404:0F0102037039330D5284832971152E1F0C,0026206B37=16222E3A0A:0F003854,20521D2106=020E1A2632:0F00175058,5D6B80382E16=1B2733030F:0F00701784831952712C2E1526271F,033806201F=2B3707131F:0F00701A17830E544C5C78,7129632E1F38208A452F16=15212D3909:0F00040370396A742E15444948,458A384F2021=16222E3A0A:0F005B261F20,2E2F1D=2531010D19:0F0003450D3329712C2E2F1575,528A63705A20587D7C12=17232F3B0B:0F00030D70332C2E3952838453542971156375,6B2019=1B2733030F:0F000301020D297115332E1F0C,165220262E=121E2A3606:0F00030102700D332E2C192971155383846375261F1E20,8D1F=33030F1B27:0F00030102700D19297115332C2B535448,2E45208A00=2632020E1A:0F00030102705283842E544779,2920454F754C3836=16222E3A0A:0F0052037029710D332C15,7545584F8A201D2121=121E2A3606:0F00074850,8A2036=0D25310119:0F00071A706A717677492923221E202726,80522E1F39=1E2A360612:0F006A385040740717,1F70631E=212D390915:0F006A1938271779,565A4575522F801F1E632B=121E2A3606:0F00010D0302703352838453297115632E,208A454F2B=0E1A263202:0F000170390D332E2971152F63751F1E20,52846A381F=14202C3808:0F000106387129,2E1F24=14202C3808:0F0001062E7129,522010=0814202C38:0F0001062871292E7C528384032C5C2A15767765,11185D8A206B08=131F2B0737:0F0001067C1F20,522900=202C380814:0F0001020D700339332C192A83842971152E1F0C20262322,065256386110=111D293505:0F000102700D332C2E297115383F631F20,0347562B=14202C3808:0F000102700D332C712E15261F201E,80036A61473831=0C18243000:0F000102700D335283845329711563,38048A7D45202A=14202C3808:0F000102702E15471F1E,294F2B452C2F268011=0D19253101:0F0001022E792D3E75663D19,472063703852292B39=222E3A0A16:0F0001022E154826271F1E203874362322,036312=0D19253101:0F000102032971152C2E19,4720637038522B15=111D293505:0F000102030D70332E3919528384532971152B2F201F0C,8D1B=232F3B0B17:0F000102030D7033528384534529711520,63475814=131F2B3707:0F000102030D332C2E195283845329716375261E2322,8D19=15212D3909:0F00010203700D332C2E1929711552838453637526202322,8D09=111D293505:0F00010203700D332E2F192971152B52838453631F20,8D33=1A2632020E:0F00010203700D332E2F1929711552838453261F201E2322,8D03=2E3A0A1622:0F0001020370332C2E2F1575261F,2971476A458352380C=111D293505:0F0001020370332E2F0D19297115637566302B2C3979,8D08=000C182430:0F000102037039297175261F1D21,454F2E1563410F=17232F3B0B:0F0001020370390D3319297115632E2C752620212322,8D07=3606121E2A:0F0001020370390D332C1929712E157563548384534C,20248A38=16222E3A0A:0F0001020370390D1952838453542971631F0C,152036=14202C3808:0F00010203703915632719792322,80262045297158750F=111D293505:0F00010203528384157033,752971206B452F2B262E05=3404101C28:0F00010206030D7129302F79802D7C2B5C4744,11701D2052843833=111D293505:0F00010206181139702E1F686F6A792D2C304E153375664923221D21,52296B0D800D=15212D3909:0F000102070D70332C2E19528384297115637526201E2322,8D05=2C38081420:0F0001021A175D2C19152E302F7183846379,8A20704F7545410A=131F2B3707:0F001A651707,565A58202E1F476320=121E36062A:0F11707B7C5271291E20,2E1F39=111D293505:0F11700001522E71291F20,2B07=131F2B0737:0F11700001397129,2E2002=111D293505:0F11707129,2E1F2002=131F37072B:0F1152702E2F71291F20,000103=131F37072B:0F1152702E2F71291F20,7A3A=111D293505:0F117B7C2C2E71291F20,520300=111D350529:0F110001702E2F71291F20,0621=101C280434:0F11000170717B,522E1F0A=06121E2A36:0F110001708471292E1F20,03388051561C=121E2A3606:0F1100017B7C702E7129,522B22=2D39091521:0F110039702C2E522F1574487B7C2D4E804B,098A204538612B=05111D2935:0F1118795B65170002195D,52382E8A201E=2531010D19:0F111829711500010370390D332E750C201F,4552832F382B8004=2A3606121E:0F1118175C000301027039450D29332C2E2F15631F,8A582020=31010D1925:0F1118032A0D545283841A802D2C2E2B71296366774744201F26232221,010900150C06=2C38081420:0F11180300706A2E1549466319,292F26806B382B20754506=2E3A0A1622:0F1118528384530001035C702971152B332C2E63201F1E23222621,6B75452D4F802E=111D293505:0F1118060300017B7C792E39767566261F20,7129805136=232F3B0B17:0F111800171A454F514E3A3871157765443D23221E262720,80612E1F1C=212D390915:0F11180003706A4F0D332C2E192971155363751F20262322,524746416128=3B0B17232F:0F111800037039450D2971332C632026,1F2E2B38528327=3B0B17232F:0F11180006032A0D70332E011954838471152C202322,58477D630C=0814202C38:0F1118000106287129705B032C2E302F802D4E2B201F,528458384108=380814202C:0F11180001027039302971542F7526201E,63472E151F583A=1E2A360612:0F1118000102030D70332C2E192971158384535426201E2322,471F1B=1F2B370713:0F1118000102030D70332C2E195283845329711563261F0C20,4745752522=3505111D29:0F1118000102030D70332E2C192971153953631F0C262720,5284612528=390915212D:0F111800010203700D332C2E192971152F4B49471F270C2322,52562B2029=390915212D:0F111800010203391929710D1552838453,2075708A456309410F=0A16222E3A:0F111800010206032A0D097170292D302F1575761320,521F47251D=1F2B370713:0F18000102111A1703154F2C2E382D2F807566,7163708A1F207D2A=05111D2935:0F111800017C5C2C2E7129,527015382021=2B3707131F:0F11185C0370332D152322528384636626271E,2F292C2E1F00010601=2430000C18:0F11185C0001092A0D7014692983847B7C2C2E302F802D2B,06454F208A2E=0D19253101:0F11181200171A7919547638,5215201D09=3A0A16222E:0F1A1716007015713F261F2720,5263587D2B470304=111D293505:0F1A0070153871291F20,7A7629=010D192531:0F181179005B712980152D4E2A0D533358,5270208A11=0814202C38:0F181138171A7975665B52845415,47701F8A2013=121E2A3606:0F181117795B5C007054292A0D690403332D2C2E66632B3D,8A454F3822=121E2A3606:0F1811705200012E71291F20,382A=16222E0A3A:0F1811705200012E71291F20,062B27=14202C0838:0F18117052000171291E20,2E1F27=16222E0A3A:0F18117000012E71291F20,527A06=111D290535:0F1811700001062E2F1F20,712912=14202C3808:0F181100062839707952542C2E302F03565A7566441F1E,0D29802B2029=1824300C00:0F181100012C2E7129,522025=121E2A0636:0F18110001261F20,03522E=0915212D39:0F18110001702C2E7129,6F454F098A2025=030F1B2733:0F18110001702C2E71291F0D2B152F2127,5283162014=16222E3A0A:0F18110001707B7C0D7129,52565A152B2034=17232F3B0B:0F1811000104037115454F7677657B7C392023222726210C,52092E1F27=3707131F2B:0F181100010603797B7C802D302F2B6743441F202322,2952477D2528=14202C0838:0F181100017B7C2E71291F20,036F33=0D19253101:0F18110001027939706954528384685D15565A75201E1D26,29032E11=182430000C:0F1811000102062A0D2C2D804B2B672E2F7129,70471F8A2030=17232F3B0B:0F5C707971292C2E0E032A0D6A804B2D8C2B3348634C,52110915462031=15212D3909:0F5C5B0001032A0D7052842C2E71291F20,1118517D462B=0F1B273303:0F5C111800015B712952841F20,756A251A=2733030F1B:1545332C2E2F84836375662620,0F0003700D71292B1C=0E1A320226:1516291211020056,06382007=000C182430:1551000403706A454F3A3D771F262322271E1D21,382B41522016=17232F3B0B:1500443626271F1E,29710F47380D19520337=182430000C:150001021745512E443D65262322,2B63387C18=192531010D:151A83842627202322,580F7003632E1F297C26=0E1A263202:15391A302F83845475662627201E,0F702E4629004708=3606121E2A:5B000102073911522C302F3A678C363F33490D482425200C1E2322,0F15382E1F6116=1E2A360612:5B71297000010611182A0D39792C2E332D4E80151F202621,52454F3804=2C38081420:5B11180001020328700D332C2E195283847115632F751F2720,290F476630=0C18243000:201E27262322,8902=3404101C28:2A0D11180F52848353037039156358332C2E,3820002628=010D192531:4089,030F565A61206B27=1824300C00:4089,8836=1C28340410:0370833F0F6A5215,010D582E1F202C2F2938=112935051D:03700F,79192C2E2D715275262322271F201D2136=112935051D:0370110F45510D3371290941614C522623222720,8D3B=152D390921:03047039171A533852443D363F,8D11=0F1B273303:030402111A16175B4F3A2B153E0079015D54528483696A51,7006200F05=0F1B270333:03041A174533302F56795B3E808339528454,700F292026=121E2A3606:037B7C2E2F261F20,0F14=1E2A360612:030270170F45513A2C71295283842A0D532D24252623222720,155A382E1F2F=1B2733030F:03027011170D332D2C2E2F716152838454,010F201F2C=121E2A3606:03027039450D332C2F2D2971528384636626202322,581535=212D390915:03020E0F18110D332C2E2D2F4971293E615244756653,8A202531=1B2733030F:030102703945802D2C512B7129092322270C7566,112E528325=2D39091521:030102062C2E543E3D636679,380D19462971001F=293505111D:03111A171538193E3F,0F632C2E70454F200C19=17232F3B0B:031A2B7915656A,0F177001204529710D632E2F02=32020E1A26:033945302F838475262720,297071000F2E1F3810=17232F3B0B:0339332C2E1575201E26,0F520D631F29712A72473826=390915212D:0339332C2E302B66201D1F27,0D2971010015520F6B0E=15212D3909:03392D2E332F211D201F1E27,0F7015380029710D195824=16223A0A2E:036F791E20,522E1F31=1D29350511:5283845B79037B7C802D2C2E4E302F2B38493D4463664C1F2021,0F0D712917=15212D3909:5283845303702971150D2F,388A6A6D0F2012=111D293505:528384530370331929272E2B2F631F1D20,0F156B380E=0D19253101:528384530339454F0D297115332E2F637520,0F00705802=2A3606121E:528384530339332E152C2F58631F20,380D000F2900=283404101C:528384530003010215392C20,1112180F29560D2E1F754511=15212D3909:5283845300031929150D332C2E63,0F217045208A717521=3505111D29:5283845300010670802D2C2E4E155B201F1E232221,380F71296A0E=17232F3B0B:5283845354037029711575262720,631F58000F2E38010D=111D293505:528384000103451915332C2E631F2720,29716A0D0F7019=1D29350511:5283840001032E1570637566302F391F,0F4729712030=16222E3A0A:5283845479036A2627201E,0F380D70297115012F1A=1F2B370713:528384542E03700F111869565A7566631F1E2021,297138000C31=121E2A3606:52838454443D65002C2E15495D1F,0F417D712B38630F=0D19253101:5283845444360F11756415,2C2F29016B472E2B20381D=212D390915:528384545363000103332E15,0F1F197029710D757D2032=121E2A3606:528384546315332C2E2F26201F2322,0F0D45002971756B17=192531010D:52838454754C2971150301022E,0F63206A0938268A4117=1B2733030F:52848353000103297115332E2F19,0F8A514F6A6620754526=1824300C00:528403395B2F1E20,0F012D=0B17232F3B:5254700001020612692D4E584647336375662E1F1E,71290D262037=131F2B3707:525400045B17791A565D754C7866,2E1F207C34=0F2733031B:483F89,8838=232F3B0B17:767779392623222789,152B1F1D200E=0A16222E3A:767789,528300292025=14202C3808:7665261F20,0F291A=222E3A0A16:7665262322271F201E21,0F0029807124=1824000C30:7889,292E1F24=101C283404:8D,8832=1D29350511:63767789,522E0006206B31=131F2B3707:7B7C343589,0F7038=2632020E1A:7B7C343589,520F20=0E1A260232:7B34,8812=1C28340410:02703918110F7919155283756626232227201E,012C2E1F0C29=121E2A3606:020F11161A17454F2C2E2D302F2B38434C,2070016328=1824300C00:02060418110D332C2E415B637566262322271F20,520F23=142038082C:07504089,0F010C=15212D3909:07262723221F40,0F7129523B=2430000C18:0717363F1A2C4F3A67433D8B,71290F0103471A=2531010D19:0704031118528384542D2E4E49201F1E1D2127,292B000C3B=283404101C:073F7765644889,012014=111D293505:074048261F202322,0F71454F1500018008=111D293505:07404826271F1E2089,882C=0D19253101:07565A5283845463756677261F20,010F15296120=2F3B0B1723:07487677393F89,0F2952151F1D30=111D293505:074889,06520F3808=17232F3B0B:074889,883B=131F2B3707:074889,8832=15212D3909:07762623221F1E20,000F1552296B2F2A=0D19253101:0776776A742623221F200C211D1E,11180F2F5206802B0B=04101C2834:0776776564,000F29382011=101C283404:0706397B7C794C636A48,520F7129472026=14202C3808:077C343589,880A=380814202C:076A79040363660F5D363F,52292E1F20382F15560123=16223A0A2E:076A696819,0F2918=222E3A0A16:076A171552847983546578,712970010F2D=182430000C:076A48,45752F29384C0F204F612B30=131F2B3707:076A7626271F1E20,0D0F29382F2E0E=0814202C38:07343589,065238=1C28340410:070039201F0C2789,06030F292F23=101C280434:076564,0F292002=0D19253101:073918111A17332C2E71292322271F1E20481D45548384,38002F702A=1824300C00:7C343589,8801=172F3B0B23:6A79363F65,0F292B7118=1B2733030F:6A170F19,5845754C201F4F382430=1B2733030F:6A170F1963766F,5452201F32=0C18243000:6A0339332C20528384531563,29713801000F0C47806B3B=2A3606121E:77766564000789,0F52201E8A01=202C380814:1F2027260076232289,0F29528339=0F1B330327:3435,8809=0F1B273303:34357B7C,8818=121E2A3606:34357B7C7789,0F291D=232F3B0B17:34357B7C89,0F2021=33030F1B27:34357B7C89,030F27=390915212D:34357B7C89,712917=1D29350511:3435073989,8802=2C38081420:34357C89,0111180F292006=30000C1824:34357C89,71291A=14202C3808:34357C89,8A2036=182430000C:3435000789,8835=232F3B0B17:34350089,0F2025=3707131F2B:34353989,0F2037=0D25310119:343589,0F52202D=0F1B273303:343589,0F7152290D=131F2B3707:343589,8830=121E2A3606:343589,881C=16222E3A0A:343589,8819=131F2B3707:343589,880F=15212D3909:343589,8832=14202C3808:343589,8813=0D19253101:343589,8811=17232F3B0B:343589,881E=142C380820:017018110F1A2E15495247838463462322271F,8D03=0F1B270333:0103040818111A155284262322271E20217A79708330,38472E631B=14202C3808:010670170F0E3A294152838454262322271F201E,2E1815442C=0F1B273303:01067071292C2E1F20,1103150F520A=17232F0B3B:010670181126271F202165,293816=182430000C:0106111839513A2C2E2D2F8C804B4723221F63,7152292037=0F2733031B:010203040618110F3315292A271D200C6339171A712C2E30491E21,7A21=0E1A260232:010206040318110F2E292A27200C70072C302F541F392B49,381512=1A2632020E:010206110F452C2E7129095B5226232227201F0C,58804B036B2B381C=142C380820:01023918112E2D493E52756624262322271F20,8D12=121E2A3606:008354,06462F2E1F27=030F1B2733:00797084831754,0F2E472D4E1F06=0D19250131:0079701811072C2E01060F33152627200C7A1A302F4576631F2B,8052382900=172F3B0B23:00790F072C2E0103047018111A262322271E7A302F5448637545,293815561E=101C340428:007952151E20,0F2E1F33=0F1B273303:007984831A160F1719,632E20471D6B01=152D390921:0079110F0304062A528423222627207A19701A2C2E2F5D83,294513=0F1B273303:0079181A165B332F2B262322271E2021030469702D4E49712930845D,454F05=152139092D:0079192E2F030417332D1552847A5D,4E201F=162E3A0A22:003826232277,632E20523A=0D19310125:0038262389,521513=1C28340410:00384089,0F202E157C07=04101C2834:00384089,152967631F=101C283404:00384740,0F2037=1C28340410:00387765504089,0F157C04=131F37072B:00385476,521F13=16222E3A0A:003854767789,2E1F522010=131F2B3707:003854637519,205D1D1F52151E210F=121E2A3606:003889,52201F1D4733=121E2A3606:003889,881F=212D390915:001D23221E2789,52290F2E1F202B=07131F2B37:002C7080305C784C62,2E1F472001=283404101C:004D64547589,0F292E=131F2B3707:005040,522E1F0F2C2004=3404101C28:005089,032C2E1F33=182430000C:005089,8815=192531010D:00261F23221E201D2189,8D12=131F2B3707:00261F2322271E200C89,8D1E=121E2A3606:0026271E20,2F2E1F33=16222E3A0A:002627241F1E20232289,8D33=14202C3808:002627651E20232289,881B=182430000C:00262789,292C2E1F2B2F2A=07131F2B37:00262322271F1E203F8B65,52290F038002=15212D3909:001779332D2322271E2007760304,38290F1C=1F2B370713:00173883546365756619,466115201F701D47522434=0D25310119:00170F79191A6540,712909387C2015=0E1A263202:00170F332C2E2D2F802952443F26232227201F,15637C383A=132B37071F:00170F7665776489,8D2A=390915212D:00177689,0F52804F2507=2E3A0A1622:00177179546A76,0F52443D1F2D=0915212D39:0070,0F292C2E791F13=131F2B3707:007083624C,0F38202E7D4F45471F7107=380814202C:00704F0D332C2E2D15363F261F20274C,0F2906036F4703=3404101C28:00702C2E164C157126271F1E202425363F,29386A032B0F=0F1B273303:00700F1715262720,472E386309=15212D0939:007022230726,2E17712952302F15=15212D3909:00704889,8834=1C28340410:0070784889,0345201F21=2D39091521:007007482089,2E1F58470B=0D19253101:0070071A010618110F5B52846775,6326202E=16222E3A0A:00701A17794C0F302F715475,2E454F8A20243A=0F1B330327:007018111A1617192E15382627201F656477,4F090A=0F1B273303:002E2F18110F5B3315292A26271F20210C7A70710102393E19,035A37=14202C3808:002E4344793F26271F20,03702C2F292B381A31=0E1A263202:00161A5D454F153826201E27,7D0D2904=152139092D:0004037039180F332D152952262322271F0C533A83,4117804735=1F2B370713:0004037B7C0F79494766754667,80293869208A1E=162E3A0A22:00040301067018111A0F332C15292A261E200C7A7919712F5D52838454,5617454F06=3404101C28:000403110F527079156523221E2027,0129802E1F6B1D=1830000C24:0004031A170F11332C2E302F1571292A657677451949,70201D5218=102834041C:0004031811171A5B332C2E155D52,0D29204504=17233B0B2F:00040318110F1519262322271E2021,52831F3825=3B0B17232F:00046A7966444C7765,010C202F38520F70292E31=14202C3808:003F261F202789,8836=131F2B3707:003F657789,7152290F032B3A=2632020E1A:003F651F0C2027232289,0F292B=16222E3A0A:003F89,8836=212D390915:000F76,032E1F522C292B22=2B3707131F:000F7765,2E1F7C4607=0F1B273303:000F01111A1615292A2627200C2C670279538384543E49,634512=0F1B273303:000F1320,6380382936=0F2733031B:000F1323222627,2E3829031535=0D25310119:00676589,0F200F=0C18243000:00401D232289,71290F47202B=101C283404:0040395089,8803=30000C1824:004023222089,0F291118470D=0A16222E3A:004089,0F5211=1A2632020E:004089,0F0147200B=3A0A16222E:00037039454F0D332971152C4C48,090F476341382E0A=111D293505:00037039041A26271F1E202322,0F2F2C335129452E0D3A3B=222E3A0A16:000370396A450D332F4B154C,0F208A7D41381F2E14=0F1B273303:00030401061A16170F332E71292627200C02696A45514F0D2C2D4E497A,2B0B=0F1B273303:000304111A33152D2E302F71292A5284530770022B,0F6345203B=0F1B330327:00030418111617332E2D2F292A52845407020D302B,090F452001=0F1B273303:000304080618110F1A2E2D0D3371292A2C302F7566010239454E802B,632039=2430000C18:00036A7415384878,45751F20240F522E834F2E=182430000C:000301394F2E154763751F27,0F707A802629710D192035=14202C3808:0003391983845475,2E1F0F6A702971722A0D04=0F1B270333:00483F,6338200F2A=3B0B17232F:00481F2023221E27262189,0F292C2E1B=122A36061E:0076645089,8819=202C380814:0076777566262322271F201E,0F111852290D=101C283404:00763989,0F2036=1E2A360612:00788B89,0671292E25=010D192531:00784C793989,0F29702E1F208A21=31010D1925:0006261F1E201D212322,0F2938111801=2A3606121E:00060403702C2E4C154947443D651F,0D2920=101C283404:0006522E261F20,0F712939=2632020E1A:00060724232227261F2025,520F157929382F22=31010D1925:0006547677,0F5229151F201B=0E1A320226:00061A161718110F292A0C26271F21797001022F49,470D=0814202C38:002876396577261F20,5283290F37=212D390915:0028397976771E232227,0F522E47442027=121E2A3606:006389,8822=101C280434:007B7C3989,881E=1830000C24:007B343589,8805=2E3A0A1622:00021719792B155D5466774962,010611180F292030=14202C3808:00020370454F0D3933192C2E2D156375261F202322,0F7123=0E1A260232:0002070818111A16175B153E445D5452848365647576,2038454F15=182430000C:0007385476771548,52061F2024=2D39091521:0007504089,0F29157030=15212D3909:0007504089,060F71702F2918=15212D3909:0007504089,880B=17232F0B3B:000770171989,0F2E20382F=0B17232F3B:00077089,522E1F8A202C=07131F2B37:000704036939487C4466,0F7011293821=1824000C30:000715547776,521F18=0E2632021A:0007030401021811171A0F2E2322271F1E706749528483,202F293800=0F1B330327:00077663,0F297138202C=0B17232F3B:000776776548,0F1118152E1F2017=121E2A3606:00077665776489,52830F208A14=1A2632020E:00077B7C4834353989,2952203B=2632020E1A:00076A386563,0F7D8A2066454F52754C15=1E2A360612:00076A0F3874485040,06707C2509=3606121E2A:00076A74504089,5229702C7D15=14202C3808:00076A74173926271F1E20,0F7029522B09=000C182430:00076A54196348767765,7920297115528A0D382B16=101C283404:000734357B7C3989,0F528329200C=06121E2A36:0007343589,290F7104=2E3A0A1622:0007343589,0F292F702012=182430000C:0007343589,0F71296B708003=15212D3909:0007343589,7129706300=0D19310125:0007010618111A332D302F15262322271E530270164C,560F712924=0E1A263202:000701020618111A1752848354230C7027,262038292C=111D293505:0007711F204840,010F29153814=17232F3B0B:00076527262322,1552835A201D0F382D=0D19253101:0007363F8B3989,09292C208A0F28=030F1B2733:000739483F66,0F208A2B0A=04101C2834:0007397B7C343589,0106522008=020E1A2632:0007396A48343589,0F203A=283404101C:00073934357B7C89,0F5223=3505111D29:000739343589,032010=0A16222E3A:000739343589,520F2F=111D293505:000739343589,8A200A=15212D0939:00077A7089,8817=17232F3B0B:000789,8D3B=172F3B0B23:000789,8815=1B2733030F:007C343589,881B=212D390915:007C343589,8812=15212D3909:006A79190F6F2627,6B46204538290B=380814202C:006A38075040,0F630141202B454F2D=121E2A3606:006A5040077448,702B2C0F2F292E=0B17232F3B:006A583F232227261F20,0F291547031C=232F3B0B17:006A6F391974,0F2E614447702C292F71201F38521F=31010D1925:0034353989,522E1F2B=0D19253101:00343589,060F5200=2A3606121E:00343589,7129565A01=131F2B3707:00343589,883B=111D350529:00343589,8800=152D390921:000150402627,0F292F2B1E=2733030F1B:00010F17505840,565A80385283846315=101C283404:000103020611187B7C2D4E616439201E0C26,522E474429=101C283404:0001030239450D297115332C2E4C,0F542070528438632C=101C283404:000103392E54837548,19700F58157A20381F=1830000C24:00010670175B71292A152322271E,03637C2B380F=0E1A263202:0001067052842E71291F20,030F38477533=131F2B3707:0001067011185B0D332C2E2D712909262322271F200C,0F5263250C=17232F0B3B:000106040318111A170F33292A26276A201D0C7A71077C1F1E74694F,520A=0D19253101:0001060403232226380F767754,568020152D=111D293505:000106025B75712904032D302F382B2A0D801E20,2E1F0F0C=0D19253101:00010607155B5C26271E2021165D83,38470F2920=16222E3A0A:000106073018110F3329271E0C7A0D75,3826201508=0F1B273303:00010618111A16332C2E2F2D27200C07483A450D,1552843825=0E1A263202:000102261E2027,03476F700F2971382E39=15212D3909:0001027007834878,2E388A201D17=131F2B3707:00010203450D3329152C2E2F5375,0F638A6A1D382D=0E1A263202:000102030D70332C2E29712F534426201F1E,0F38152F=121E2A3606:0001020370450D332C2E2D152971,0F52838A201D1B=1D29350511:0001020370528384631575712D2E4E3E581F1E1D,292C2B452620803A=222E3A0A16:0001020370392F2971152B54754C,458A1F0F20462C=14202C3808:0001020370392F80712B546675201E26,1F58472E152F=16222E3A0A:000102037039714515750D33,201D381F092E0F1103=32020E1A26:000102030F7039453319152E2D2F63751F0C1E20,71290D38472C=16222E3A0A:000102035270392E2D5863,0F381D2B2921201511=131F2B3707:0001020352666A,0F7020262938172F3A=2430000C18:00010203332C2E2F1558631F,0F1920707A2971264627=05111D2935:0001020311180F702E1F7952838468332D6749443E46630C1E1D21,292B2035=1C28340410:000102031118396375664819,1D4138702080291F=232F3B0B17:000102033945332C6375201D21,0F1929710D702D=101C283404:00010203390D3329152C2B751E20,2E1F54475352458316=111D293505:0001020339161745514F2C190F1A152E2D2F304979,8D13=17232F3B0B:00010203396A79637566201D211E,29387D71707A30=101C283404:000102033911170D3319152E2F0947442627201F,8D25=3505111D29:000102031811392E2D19528384543E4463751F20,152F1A290F0D=0E1A263202:0001020626232227201E,0F2E03801F0F=101C283404:0001020617385483,030F47202B6B1B=2733030F1B:000102060F17705283797823221E2027,2E712910=121E2A3606:000102062A397129797B7C2E1F2425,162F5D20262B=182430000C:0001020603691817452C2E2D498344,412B6A09633808=3A0A16222E:0001020603700F7B7C2E1F692D48302F565A586366240C21,2B151A292039=17232F3B0B:000102060717706A33392D2E4E674447482322271E210C,71292B4F2023=33030F1B27:0001020607036A5D397C2163664744,0F4E25208A08=04101C2834:000102060775261F20,71290F70150C=101C283404:00010206111803302F565A802D4E2B881F261E0C,0D0F521B=16222E3A0A:00010206090D5B7952838454685D7B7C443D77656366201F1E,030F47454F24=010D192531:000102071283542627201D210C4C78,29580F2E6352031F01=32020E1A26:00010275261E0C2322,6303706F0F292E1F19=0E2632021A:000102081A158483262322270C1E,700F292E1B=101C283404:00011A1615262322271F1E200C214C,472B0F1124=3707131F2B:00013974150726271F1E200C,0F06520D297170382B4507=17233B0B2F:000118111A16175B154C26271E200C232279302F5D528384547543,0F297C7A03=17232F3B0B:000118111A332C2E2D1571292A2627200C7A1979,387C02=172F3B0B23:000118111A332C2E2D1571292A23222627200C7A791970302F5D5283845456,387C454F1F=0E1A263202:0001081811171A160F1571292A26271E20396476452B0D,632E523813=15212D3909:00211D1E232289,8D16=0E2632021A:006526232227201F,8926=05111D2935:00657689,6B0F5225=16223A0A2E:00654C89,8D03=2A3606121E:006589,2970472008=15212D3909:001A170F5B332E2D7129261E203E5D,1503528306=152139092D:001A170F1379232227761926,71293833=1C28340410:001A1715838444363F261F1E200C2322,0F476B52036338=14202C3808:001A2B5448701938754C,152E20242510=0D19253101:0039504089,8D39=283404101C:003926271E20747677642322480C06,2E1F38=0F1B273303:0039262322271E201D210C0748766465776A,150F382939=202C380814:0039332C2E2D2F152B4644261F1E,0F7019382971637A31=192531010D:0039787989,1F2E2010=101C283404:0039787089,2E1F8A034F206B29=05111D2935:00398B7989,0F200C=131F2B3707:0039077426271F1E20,0F29713852832B632D=14202C3808:0039076A7426271F2048,0F79197029717A382C=0E1A263202:00397C343548,8929=3B0B17232F:003934357B7C89,0F2028=16222E0A3A:0039343589,8D34=16222E3A0A:0039343589,880B=111D293505:0039343589,8805=17233B0B2F:0039343589,882E=101C283404:0039343589,8806=17233B0B2F:00390103040618111A17332C2E262322271E157A7071302F45631F2075,807C2B=0915212D39:00396577647969271E2322,52012E1F2620612D=16222E3A0A:00391A6A15384C4943363F7448,0F0379472B6319=192531010D:00394C786F89,0F2E442035=182430000C:003989,882A=121E2A3606:003989,8816=13191F252B313701070D:003989,8801=0D19310125:003989,880D=0F1B273303:0018112C2E01040607332D292A09270C2322696870302F47023945,382052801C=101C340428:00190F153917701A48,472E1F200334=1F2B370713:00195475667689,5229152E2019=222E3A0A16:004C504089,0F5215470A=3A0A16222E:005C702C2F802B154C78,5A562E1F208A45466319=102834041C:0089,090F1538=131F2B3707:71297C790001062A0F802D,5215705D2F=0E1A263202:7100030170391959152E2D2F2B,0F201F4F75668A3824=030F1B2733:5483846376656419786A,298030201A=2430000C18:5452838479195D00012A0D7B7C2C2E3348156366242526201E,0F71292D=07131F2B37:54528384700001020339482D301571565A363F637566,06292B201F8A29=030F1B2733:54528384036F796A153E65,7129631D=2733030F1B:5452848303152F802C2D,2E1F208A7A700F29710C7D22=33030F1B27:118384155B20272E1F21,0F03380E=0E1A263202:1179302F842627201E,0071292E1F0E=06121E2A36:11177B7C52842C2E5B1F20,060071292F0F0E=101C283404:110F70528475660D7129,012E1F20262A=101C283404:110F03706A795215636626271E,0C012F38062C292B07=020E1A2632:110F0001702C2E7129201F,52060C=0E1A263202:110F00017052792E1F1E,71290D2B2020=293505111D:110F1A6A702C2E1952838453712F6375,45201500011D=101C340428:11037B7C2E2F7129,0F52200B=0E1A263202:11000170792C2E7129,0F52201F01=111D350529:110001527B7C2E75,0F2009=04101C2834:1100010206702D804E2B2620,0F52540D00=131F2B3707:110001392E1F20,0F712932=17232F3B0B:117154528384292C2E302D4E092A0D50407970443D,5680410023=2B3707131F:111879690001020370396A2E2D528384543E637566,0F380D58292000=222E3A0A16:111879076A1A171523221E272024,5229700F1D012E2B0C2F0B=06121E2A36:111817000106702C2E71292A0D33802D302F4E2B44,0F52252029=07131F2B37:11180F000704030D7C684580302F153867534775,70204119=2430000C18:11180F00012A0D70795D7B7C39332D2C2E4E4863664C,064F478A2037=1E2A360612:11180F000152548471702C2E2D4E303348492A156144474C63,8A201F38450618=202C380814:11180F000128032A0D7129302C2E2F2D802B09411F1E20,5284543824=2F3B0B1723:11180F0001020370391952845329712B632E7B7C792D2C8020,385D151E=293505111D:11180F0001020339700D29716375662E1F2620,3815568016=16222E3A0A:11180F000102587B7C5283847971302F804B2B497675,09612E1F201E=232F3B0B17:11180F00010E715229702E79692C2D2B15093954444C66,2F565A806132=131F2B3707:11180F71297052838454792A0D33802D153853201F1E212627,012F56476628=3707131F2B:11180F71297000010604032A0D793969302F33802D636675,201F52565A1E18=1D29350511:11180F5C000102030D332C2E195329711563261F202322,52843A=202C380814:11180370392A0D3329712C2F156375795B5D,450C8A00382E1F20010C=3A0A16222E:11185283847975661271393D692D15565A201E262322,292F060D0C02=30000C1824:111852838470795B302F404533802D152B39201E23221D212726,0F2E1F010D2923=2D39091521:111852838453546319297115030D332B2C,060F8A2E38201F38=0D19253101:111800020D041A796933483E5347446563751F1D212026,010F09150C17=2430000C18:1118000717161A2C2E3371292B56433D6375363F,0F010347208A09=020E1A2632:111800012A0D2C705271292E201F,1538617904=30000C1824:11180001032A0D70795B2C2E302F802D4E152B33714161201F26,520958470A=000C182430:11180001020439332C2E302F2B5844477515634C1F2721,0F520D19267A2971702037=232F3B0B17:111800010206037939695483845D2D2E4E446375661F262120,0F52290D7123=31010D1925:111800010206071979697C67474475664C,0F16298A2014=182430000C:11187129705B79000106032A0D397B6F7C802D2C2B61756627261E0C1D21,0F2E15414732=192531010D:111871545283842979397B7C69152B2A0D33485324251F1D1E26,6B00702F800C201E=1F2B370713:5D0007363F232227261E21,037C0F471F202E=0E1A263202:6526232227201F,880E=111D293505:653989,8806=131F2B3707:363F6526232227201E89,8832=1A2632020E:1A454F548384,881D=121E2A3606:1A38712975,0F201A=0E1A263202:1A162623227954,0001710F290C=0F1B273303:1A16170F13152654,3852204F32=0F1B273303:1A5D453A332C2E2F4B25262322271F201E1D21,000F704723=2F3B0B1723:3950177089,522E1F0F201A=1D29350511:39701117302F713819297566,004551152C2E201D1F34=121E2A3606:393589,881A=15212D3909:393589,882C=182430000C:393589,8825=101C283404:393589,881C=2531010D19:394089,71294709636F7C440D=0D19253101:3948007889,8D38=2430000C18:394889,8811=111D293505:394889,882A=0E1A263202:3907,8807=0D19253101:39343589,8831=101C283404:393489,8801=222E3A0A16:390050404C89,0F528329692018=131F2B3707:39006A26201F,0F520D38580629712B09=380814202C:390001022C2E302F1575804B2D261F20,0D0F0319707D5229717A15=17232F3B0B:3989,8D11=0A16222E3A:181179838454637566,0F5229012007=111D293505:18117915384C,52200E=0C18243000:1811795B032C2E302F802D4163754C27261E1D2120,010D0F29521F29=16222E0A3A:1811795B5466,01202F=192531010D:181179000607040D03302F5283844F3A45512B1533664C47,090F702E208A2B=0B17232F3B:18117900012C2E5B1F20,0F710D52291A=122A36061E:181179190E332C2E2D52637566262322271F20,8D02=0F1B273303:181117332C2E1526232227201F1E3E,38030F522922=142038082C:181170792C2F7129,52201F=121E36062A:18117001061579,71292023=121E2A3606:18117000012C2E7129,522024=3505111D29:18110F3900010203700D3329711563752E1F0C201D,38525D1A=101C283404:18110F197983842E230C271F1E7A70525463,2620291503=111D293505:1811002E1F8384,0F2022=1824000C30:181100012C2E2F1F,0F3821=142038082C:181100012C2E2F1F20,0F5229=14202C3808:181100015B3875,2E2034=15212D3909:181100012A0D2C2E2F2B2D304E447129841F,0F09416138200F=0814202C38:181100012A0D52842953411E20,2E1F0F47152F=131F2B3707:18110001032A0D845B7129302F791533536678,0F208A1F1D33=17232F3B0B:18115452840001712970802D2C2E302F2B2A0D78791F,0F204758610E=0F1B273303:18111A16175B3315262322271F1E201D215D838454433E363F754551,00030F290D=0C18243000:18115C0001702A2C2E2F5283847129795B6375802D154C,1F208A2407=15212D3909:88,262052830D=17232F3B0B:88,8D17=102834041C:88,8D0B=15212D0939:88,8D24=121E2A0636:88,8D09=17232F0B3B:88,8D13=111D293505:1979,3F2F2E45207D37=112935051D:1966583F6589,8831=16222E3A0A:4C4089,880C=0C18243000:4C78,297172380D2A2E0F47484112=16222E3A0A:5C0F1811790070528471291F20,2F0380512514=1C28340410:5C0001020652835B0E03804B2D4E2B752024210C,292E565A36=1A2632020E:5C11180001027170520D2984832B15200C,03802E386333=15212D3909:89,6B34=111D293505:89,8D";
  LunarUtil.TIME_YI_JI = "0D28=,2C2E2128=,2C2E0110=,2C2E0C1F=,2C2E7A701B1C=,01022308=,01026D003026=,000106037A702D02=,000106037A702802=,000106037A703131=,000106037A70341B=,000106087A701F0E=,000106087A702E15=,000106087A702C2E0E39=,000106087A702C2E0D2B=,881727=,88032D=,88352F=,882B2F=,882125=,882A22=,880C1E=,880220=,88161A=,882018=,883422=,880113=,880B11=,883315=,882915=,881F17=,88150D=,88122E=,88302A=,88262A=,883A28=,880826=,881C2C=,881905=,882303=,880F09=,88050B=,883701=,882D01=,88060C=,882410=,881A12=,882E0E=,88380E=,881010=,883630=,881834=,880E38=,882232=,882C30=,88043A=,881E0A=,880006=,883208=,880A04=,881400=,882808=,883137=,883B35=,882737=,881D39=,88133B=,880933=,88251D=,882F1B=,881B1F=,88111D=,880719=,88391B=,88212D=,7A702C0B15=,7A70551515=,7A70552D00=,7A7D2C2E1334=382C,000106083528=382C,7A70000106080504=382C7A6C55700F197120,00010608223A=380006082C,01026D0D2C=380006082C,01027A70551D30=380006082C0F71295283,01027A703636=380006082C0F71295283,0102416D1226=380006082C7A706C550F297120,0102251C=380006082C7A6C55700F197120,01026D2300=3800010608,2C2E0324=3800010608,7A702C2E082E=3800010608,7A70552C2E3B34=38000106082C,2F8026330C=38000106082C,2F80267A701622=38000106082C7A70556C0F197120,1904=38000106082C7A6C55700F197120,1514=38000106087A70556C0F197120,2C2E3138=38000106087A70556C0F197120,2C2E0B10=38000106087A6C55700F197120,2C2E2B28=387A6C55700F197120,000106082C2E2E16=38082C,000106037A700E3A=38082C,000106037A703708=38082C6C550F197120,000106037A701B20=38082C6C550F197120,000106037A70111C=38082C6C550F197120,000106037A703A2D=2C38,000106082733=2C38,000106081015=2C38020F71295283,000106083817=2C2920,7A700F03=2C2920,616D1839=2C292070556C100F,00010608161B=2C2920020F7100010608,302B=2C2920556C0F1971,7A701E07=2C2920010F,1B1B=2C2920010670100F00,352B=2C292000010206100F70,082B=2C292000010206100F707A,0C21=2C292000010870556C100F7A,0617=2C29206C0F1971,7A70552807=2C29207A70556C0F197100010206,122F=2C29207A706C55100F1971,1017=2C29207A706C55100F1971,2731=2C20,616D0436=2C2070550F,7A7D01022E12=2C200F71295283,01021831=2C20556C0F1971,7A702912=2C20100F52,01026D1D33=2C807138152952,000106080E31=2C80713815295270556C100F,000106083201=2C80713815295270556C100F7A,000106080327=2C80713815295202100F,000106037A702B2B=2C80713815295202100F,000106037A702801=2C80713815295202100F,000106083639=2C80713815295202100F7A7055,00010608341D=2C807138152952556C100F,000106037A701B23=2C807138152952010F6C55,7A70302D=2C8071381529520102100F7A7055,2231=2C8071381529520102100F7A6C55,1F13=2C80713815295200010206100F20,7A70313B=2C8071381529526C550F,000106037A701A15=2C8071381529527A70550F,000106080219=2C8071381529527A70556C0F19,000106082E0D=2C80713815295208556C100F,000106037A70161F=2C80711529525670556C100F,000106083813=2C80711529525670556C100F,000106082D05=2C807115295256020F7A706C55,2237=2C80711529525602100F,000106081F0D=2C80711529525602100F55,000106037A702627=2C8071152952560102100F7A706C,2C33=2C8071152952560102100F7A706C,0939=2C80711529525601100F7A7055,416D021F=2C80711529525600010206100F70,0E37=2C80711529525600010870556C10,2129=2C8071152952566C550F,7A702519=2C8071152952566C550F19,7A702417=2C8071152952566C55100F19,000106037A70043B=2C8071152952566C55100F19,000106037A700C1B=2C8071152952566C55100F19,7A703B31=2C8071152952566C100F19,7A705500010603172D=2C8071152952567A70550F,416D3A2F=2C8071152952567A70556C100F,1901=2C8071152952567A706C55100F19,1119=2C8071152952567A6C55700F19,1C2B=2C80711529525608556C100F,000106037A701403=2C80711529525608556C100F,000106037A70071D=2C80711529525608100F55,000106037A701908=292C20,7A7D01026D2E0F=292C200102100F7A7055,032C=292C20000608,0102071C=292C206C550F1971,000106037A700E33=292C207A70556C000108,0503=2920550F,7A702C2E0721=2920556C100F,7A702C1225=2920000108556C100F,7A702C2E1F11=2900010870556C100F7A,032C201A11=297A70556C100F,032C200E35=297A70556C100F,032C20000A=70556C0F197120,7A7D3A29=70556C100F2C20,000106081C25=70556C100F2C20,000106082805=70556C100F2C20,000106082F20=70556C100F2C20,00010608150C=70556C100F29522002,7A7D000106033314=70556C100F,00010608032C20122A=70556C08,7A7D000106032415=70100F2C715220,000106081A0D=4B0F2C20,000106037A701902=4B0F2C20,000106080E3B=4B0F20,7A702C000106032E17=0F2C09382920,7A7000010603363B=0F2C093829206C55,000106037A70082C=0F29528320,7A2C71707D01026D0718=0F712952832C20,7A7D01021C26=0F712952832C20,7A7D01026D3918=0F712952832C2038000608,01027A70552126=0F712952832C2010,01021330=0F712952832C207A7055,01021118=0F712952832C207A7055,01023524=0F715220,7A70552C2E3419=20556C0F1971,7A702C2E1D31=2000010206100F,7A702C1E05=0270290F2C207A,00010608212C=0270550F,00010608032C200C23=0270550F,00010608032C203706=0270550F20,000106082C2E2520=0270550F20,7A7D000106032E13=0270550F202C807115295256,000106081620=020F29528320,000106087A2C71707D0112=020F2952832055,7A2C71707D000106030F08=020F20,7A7055000106032A23=020F712952832C20,2521=020F712952832C20,000106082F21=020F712952832C20,000106080003=020F712952832C20,7A700432=020F712952832C2038000106086C,7A701E03=020F712952832C2070556C10,000106081623=020F712952832C2001,2236=020F712952832C2001,000B=020F712952832C2001,7A70552C36=020F712952832C20013800,416D341E=020F712952832C20017055,7A7D0E32=020F712952832C200110,7A7D0329=020F712952832C2001107A706C55,262D=020F712952832C20017A7055,1229=020F712952832C2000010608,122D=020F712952832C2000010608,1011=020F712952832C2000010608,0A0B=020F712952832C2000010608,1F0F=020F712952832C2000010870556C,1A0E=020F712952832C206C55,7A703312=020F712952832C2010,000106037A70172A=020F712952832C2010,7A7055000106033B3B=020F712952832C2010,416D000106037A700B12=020F712952832C20106C55,000106037A700615=020F712952832C207A7055,3203=020F712952832C207A7055,201B=020F712952832C207A706C5510,2023=020F712952832C207A6C7055,2A1B=020F7129528320,000106087A702C2629=020F7129528320,7A702C2E3709=020F7129528320,7A702C000106083A24=020F7129528320,7A70552C2E341A=020F712952832038000106087A70,2C2E1C2D=020F712952832001,7A702C2E0611=020F712952832001,7A702C2E021A=020F712952832001,7A7D2C2E3815=020F71295283200100,7A702C2E3024=020F71295283200110,616D2C2E093B=020F71295283206C55,7A702C2E000106030505=020F71295283206C55,7A702C030C1A=020F71295283207A706C55,000106082C2E3705=020F712952837A706C55,032C201F0C=02550F20,000106037A700508=02550F20,000106037A703029=02550F20,000106087A702C2E3027=02550F202C807115295256,000106037A703526=02100F2C29528320,000106037A70150E=02100F2C29528320,00010608380F=02100F2C29528320,000106083527=02100F2C29528320,7A70000106031C27=02100F2C2955528320,000106081227=02100F2C29555283207A706C,00010608060F=02100F2C29555283207A706C,000106081D34=02100F7020,7A7D000106030F02=02100F7055528315,2F8026000106083920=02100F7055528315,2F802600010608212A=02100F7055528315,000106082A20=02100F7055528315,000106083A26=02100F7055528315,000106080439=02100F7055528315,000106080008=02100F7055528315,000106081B21=02100F7055528315,00010608071B=02100F7055528315,000106080D24=02100F7055528315,000106082C2E2C32=02100F7055528315,000106082C2E2B2C=02100F7055528315,00010608032C201402=02100F7055528315,00010608032C20391C=02100F7055528315,7A7D000106031F10=02100F705552831538,2F8026000106082D06=02100F70555283157A,2F802600010608290D=02100F20,7A702C000106032416=02100F20,616D000106037A702C34=02100F20292C,7A70000106031C2A=02100F528315,7A7055000106032234=02100F528315,7A7055000106032A21=02100F55528315,000106037A703313=02100F55528315,000106037A700509=02100F55528315,000106037A702D03=02100F55528315,000106037A700613=02100F55528315,000106037A702235=02100F55528315,000106037A70391D=02100F55528315,000106037A70100F=02100F55528315,000106087A702C111B=02100F55528315,000106087A702C2E2916=02100F55528315,7A2C71707D000106030430=02100F55528315,7A2C71707D000106033B32=02100F55528315,7A2C71707D000106081903=02100F55528315,7A702C2E000106033A27=02100F55528315,7A702C000106030931=02100F55528315,7A702C000106030C1C=02100F55528315,7A70000106032735=02100F555283152C8071,000106037A700B13=02100F555283152C807138,000106037A701517=02100F555283152C807138,000106037A702917=02100F555283156C,000106037A703136=550F522010,7A2C71707D01022A1E=550F715220,7A702C2E1333=550F715220,7A702C2E000106081405=556C,000106087A702C2E0433=556C,7A70000106083B38=556C0F197120,7A702C2E1E01=556C0F19712001,7A702C2E190B=556C000108,7A70230B=556C000108,7A702C2E1A0F=556C0001082C807115295256,7A701830=556C0008,7A2C71707D01023814=556C100F295220,7A2C71707D03082F=556C100F295220,7A702C0C1D=556C100F295220,7A702C2E00010603021D=556C100F295220,7A70000106031121=556C100F2952202C,7A701835=556C100F2952202C80713815,000106037A703B30=556C100F29522002,000106037A70290C=556C100F29522002,7A70000106030930=556C100F2952200238,000106037A702B27=556C100F2952200102,7A702C2E3812=556C08,000106037A701012=556C08,000106037A701621=556C08,7A702C2E000106033209=556C08,7A702C2E000106032021=556C082C807138152952,000106037A700009=556C082C807138152952,000106037A702A1D=807138152952000170100F,032C200A05=807138152952000170100F,032C20273B=8071381529527A706C550F,032C203423=80711529525600010870556C100F,032C201511=80711529525600010870556C100F,032C20183B=80711529525600010870556C100F,032C203311=010F2C80093829206C55,7A702B29=010F2C80093829206C55,7A70616D3A25=010F2C09382920,7A70550825=010F2C093829207A6C5570,201E=010F09382920,7A702C2E352E=010670100F2C71522000,1C28=010670100F7152207A6C55,2C2E2E11=0106100F7152,7A70032C203205=0106100F71526C,7A70032C202A19=0102290F20,7A702C2E2A1F=010270290F2C207A6C55,2413=010270290F2C207A6C55,0437=010270290F2C207A6C55,0935=010270550F,032C201B18=010270550F20,2B24=010270550F20,2F80261906=010270550F20,2C2E2732=010270550F20,2C2E071A=010270550F20,2C2E3700=010270550F20,7A7D1724=010270550F203800,2F80263921=010270550F202C29,416D290F=010270550F202C807138152952,1619=010270550F202C8071381529527A,3207=010270550F202C80711529525600,0829=010270550F2000,060D=010270550F2000,0001=010270550F2000,2736=010270550F207A,1B1E=010270550F207A,2C2E140B=010270550F207A6C,0114=010270550F7A6C,032C202C3B=010270550F7A6C,032C20201F=0102550F20,7A702C1A13=0102550F20,7A702C3637=0102550F20,7A702C280B=0102550F20,7A702C223B=0102550F20,7A702C032D04=0102100F2C29528320,7A701409=0102100F2C29528320,7A70552307=0102100F2C2952832000,0005=0102100F295283,032C207A700A00=0102100F2955528320,7A2C71707D082D=0102100F2955528320,7A702C2E2809=0102100F295552832000,7A702C2E2B2D=0102100F7055528315,021E=0102100F7055528315,0C20=0102100F7055528315,2F80263420=0102100F7055528315,2F80261510=0102100F7055528315,2F80262E10=0102100F7055528315,2F80262806=0102100F7055528315,2F80263134=0102100F7055528315,2F80261D38=0102100F7055528315,2F8026251A=0102100F7055528315,2F80263A2A=0102100F7055528315,2F80267A7D1120=0102100F7055528315,2F80267A7D0824=0102100F7055528315,2C2E1E00=0102100F7055528315,2C2E7A2F1D=0102100F7055528315,032C200A06=0102100F7055528315,7A7D2C2E1C2E=0102100F70555283153800,2F80261832=0102100F70555283153800,2C2E280A=0102100F70555283153800,2C2E320A=0102100F705552831538007A,2738=0102100F705552831538007A6C,2F80260720=0102100F705552831538007A6C,2F8026032B=0102100F70555283152C292000,1907=0102100F70555283152C292000,3703=0102100F70555283152C292000,2739=0102100F70555283152C29207A,251B=0102100F70555283152C29207A,2B25=0102100F70555283152C29207A6C,1331=0102100F70555283152C207A,0D29=0102100F70555283152C80717A,1B1D=0102100F70555283158071,032C200D2D=0102100F705552831500,1725=0102100F705552831500,352D=0102100F705552831500,0C19=0102100F705552831500,150F=0102100F705552831500,3025=0102100F705552831500,0F07=0102100F705552831500,1E09=0102100F705552831500,251F=0102100F705552831500,010C=0102100F705552831500,2F80261A10=0102100F705552831500,2F80261016=0102100F705552831500,2F80260934=0102100F705552831500,2F80262910=0102100F705552831500,2F80267A7D1A14=0102100F705552831500,2C2E2304=0102100F705552831500,7A7D3421=0102100F7055528315002C2920,212F=0102100F7055528315002C807138,111F=0102100F7055528315002C807138,3135=0102100F7055528315008071,032C200828=0102100F7055528315007A6C,2022=0102100F70555283156C,7A7D140A=0102100F70555283156C,7A7D2C2E2127=0102100F70555283157A,1618=0102100F70555283157A,0B0F=0102100F70555283157A,1836=0102100F70555283157A,172E=0102100F70555283157A,2F8026352A=0102100F70555283157A,2F80262B2E=0102100F70555283157A,2F8026082A=0102100F70555283157A,2F80262306=0102100F70555283157A,2F80263702=0102100F70555283157A,2F80262C38=0102100F70555283157A,2F80261E06=0102100F70555283157A,2F80261B1A=0102100F70555283157A,2F8026032A=0102100F70555283157A,2C2E1F14=0102100F70555283157A,2C2E3810=0102100F70555283157A,2C2E262C=0102100F70555283157A29,032C20201A=0102100F70555283157A00,2F80260A02=0102100F70555283157A00,2F80261838=0102100F70555283157A6C,2F80260E34=0102100F70555283157A6C,2F80260438=0102100F70555283157A6C,2C2E2F1A=0102100F70555283157A6C,2C2E2305=0102100F528315,7A70553525=0102100F5283152C8071,7A70550723=0102100F528315807138,7A7055032C200D2A=0102100F55528315,2F80267A2C71707D3316=0102100F55528315,2F80267A2C71707D1224=0102100F55528315,2F80267A2C71707D212E=0102100F55528315,2F80267A700616=0102100F55528315,2F80267A70380C=0102100F55528315,2F80267A700434=0102100F55528315,2F80267A702A18=0102100F55528315,7A2C71707D2628=0102100F55528315,7A2C71707D100C=0102100F55528315,7A2C71707D2F80261729=0102100F55528315,7A701F15=0102100F55528315,7A70240E=0102100F55528315,7A703632=0102100F55528315,7A701339=0102100F55528315,7A700115=0102100F55528315,7A702C2C37=0102100F55528315,7A702C320B=0102100F55528315,7A702C3206=0102100F55528315,7A702C2E2238=0102100F55528315,616D2F80267A2C71707D3816=0102100F555283153800,2F80267A701406=0102100F555283153800,2F80267A700111=0102100F555283152C8071,7A700501=0102100F555283152C8071,7A70370B=0102100F555283152C807138,7A703B37=0102100F555283152C80713800,7A701C2F=0102100F555283152920,7A702C240F=0102100F555283152920,7A702C0A03=0102100F555283152920,7A702C0221=0102100F55528315292000,7A702C2E3317=0102100F55528315292000,7A702C2E3634=0102100F5552831500,2F80267A2C71707D3028=0102100F5552831500,7A2C71707D111A=0102100F5552831500,7A2C71707D071E=0102100F5552831500,7A2C71707D2913=0102100F5552831500,7A702F19=0102100F5552831500,7A702301=0102100F5552831500,7A702C3919=0102100F5552831500,7A702C3B33=0102100F5552831500,7A702C2E0223=0102100F5552831500,7A702C03032F=0102100F55528315006C,7A702C2E262E=0102100F555283156C,2F80267A70032E=0102100F555283156C,7A2C71707D0F0B=0102100F555283156C,7A701D3B=0102100F555283156C,7A702C2E030116=01100F1571292C20,2F80267A703200=01100F1571292C20,7A7055370A=01100F1571292C2000,7A701B22=01100F1571292C2000,7A701E04=01100F1571292C2000,416D1336=01100F1571292C20007A70556C,391A=01100F1571292C20007A6C7055,1C24=01100F1571292C207A7055,2F80260D2E=01100F15712920,7A702C2E2D0A=01100F15712920,7A702C2E2800=01100F15712920027A7055,2C2E251E=01100F157129207A70556C,2C2E1228=01100F157129207A70556C,416D2C2E050A=01100F5220,7A70550000=01100F5220,616D2624=01100F5220,616D2F80267A702804=01100F5220006C,7A70550F06=01100F52207A70556C,2C2E2F1E=01100F52207A70556C,2C2E1014=01100F527A70556C,032C20161E=01100F712920,7A702C2E0A0A=01100F71522C2920,616D161C=0070100F292C20,01020F04=0006100F7020,7A7D01026D183A=0006100F7020,616D0102201C=0006100F20,7A2C71707D01026D1D37=000170100F292C20,2F18=000170100F292C802038,161D=00014B0F,032C201338=00014B0F2C2002,2F80261728=00014B0F20,2C2E0F0A=00014B0F20,7A2C71707D1833=00014B0F20,7A702C1407=00014B0F20,7A702C1401=0001060838,2C2E1123=0001060838,416D032C202019=000106082C38,2C31=000106082C38,391F=000106082C38,2523=000106082C38,7A70416D1C29=000106082C38020F71295283,3811=000106082C38020F71295283,7A700937=000106082C386C550F197120,7A700117=00010252100F29202C7A706C55,1337=00010206700F202C807138152952,3A2E=00010206100F7020,616D0610=00010206100F20,7A2C71707D0328=00010206100F20,7A700F01=00010206100F20,7A702C3310=00010206100F20,7A702C2E3139=0001100F298020,7A702C2625=00010870556C100F2C20,1909=00010870556C100F2C20,391E=00010870556C100F2C20,2124=00010870556C100F2C20,2F80267A7D0F00=00010870556C100F2C2038,2D09=00010870556C100F2C2002,0500=00010870556C100F2C207A,2C39=00010870556C100F2C207A,2518=00010870556C100F2C207A,0B0C=00010870556C100F2C207A,2F80262911=00010870556C100F7A,032C200007=000108556C100F2C2029,7A700A07=000108556C100F2C2029,7A701332=000108556C100F20,2C2E7A70100D=000108556C100F20,7A702C2E2239=000108556C100F20,7A702C2E0A01=000108556C100F20,7A702C2E380D=0001086C100F2C20,7A70551D36=0001086C100F2C20,7A70552F1F=000108100F70552920,010D=000108100F70552920,616D0507=000108100F705529202C80713815,0B0D=000108100F705529202C8071157A,3133=000108100F7055292002,2309=000108100F7055292002,416D0002=000108100F705529207A,2F80263202=000108100F705529207A,2F80263638=000108100F705529207A,2C2E2A1A=000108100F705529207A38,2F80262414=000108100F705529207A6C,2C2E2E14=000108100F552920,7A2C71707D1404=000108100F552920,7A2C71707D0B17=000108100F552920,7A70330D=000108100F552920,7A702C172F=000108100F552920,7A702C2E3707=000108100F5529206C,616D7A702C2E302E=6C55700F197120,2C2E7A7D0C22=6C55700F197120,7A7D01026D1E02=6C550F297120,000106037A703923=6C550F297120,7A702C2E03230A=6C550F1920,7A2C71707D240C=6C550F19200210,7A2C71707D000106031A16=6C550F197120,000106037A701513=6C550F197120,7A703A2B=6C550F197120,7A701837=6C550F197120,7A702F23=6C550F197120,7A702F22=6C550F197120,7A702D07=6C550F197120,7A702C2E3922=6C550F197120,7A700102093A=6C550F197120,7A70000106031B19=6C550F197120,616D7A70071F=6C550F197120,616D7A702C2E212B=6C550F197120,616D7A702C2E000106032734=6C550F197120292C,000106037A700325=6C550F1971200001020610,7A702C122B=6C550F19712008,000106037A702411=6C100F2952,7A7055032C20010E=100F2C29528320,01023704=100F2C29528320,0102363A=100F292C206C55,000106037A702B26=100F2920,7A2C71707D01026D302C=100F7055528315,01021E08=100F7055528315,01022730=100F7055528315,01021512=100F7055528315,010200352C=100F7055528315,7A7D01026D2F1C=100F7055528315,7A7D01026D0222=100F70555283153800,01026D2412=100F70555283157A,01022230=100F70555283157A,0102060E=100F70555283157A6C,01022C3A=100F70555283157A6C,01026D1F12=100F1571292C20,01026D3B36=100F1571292C20,01026D1516=100F1571292C20,000106037A702302=100F1571292C20,000106037A701D32=100F1571292C20,000106082F8026330E=100F1571292C20,000106086D2A1C=100F1571292C20,7A7001026D313A=100F1571292C20,7A7000010603341C=100F1571292C20,416D7A70000106032B2A=100F1571292C2002,000106037A700326=100F1571292C20556C,000106037A70273A=100F1571292C2000,01026D0722=100F1571292C2000,01026D2E0C=100F1571292C206C55,000106037A701408=100F1571292C207A706C55,01022020=100F1571292C207A706C55,000106081726=100F1571292C207A6C7055,0102290E=100F1571292C207A6C7055,000106080932=100F1571292C207A6C7055,000106080D26=100F52,00010608032C20100E=100F5283153800,01027A70550B16=100F5220,2F8026000106081122=100F5220,6D010200133A=100F5220,01026D1F16=100F5220,000106037A703132=100F5220,000106083B3A=100F5220,000106082522=100F5220,00010608190A=100F5220,000106082C2E021C=100F5220,7A70000106030936=100F52202C,01026D3A2C=100F52206C55,01027A701A0C=100F52206C55,000106037A700E30=100F52206C55,000106037A700A08=100F52207A706C55,000106083204=100F52207A6C5570,01026D0B0E=100F55528315,01027A2C71707D0004=100F55528315,7A2C71707D01026D1D3A=100F55528315,7A2C71707D01026D3418=100F5552831500,7A2C71707D0102201D=100F712920,7A702C2E00010608030E36=100F71522C2920,01023635=100F715229,00010608032C20021B=7A70550F2C715220,1900=7A70550F715220,2C2E0A09=7A70556C,00010608172C=7A70556C,00010608032C200B14=7A70556C,00010608032C202914=7A70556C0F197120,2C2E0938=7A70556C0F197120,000106082C2E111E=7A70556C000108,0502=7A70556C000108,2F80260D2F=7A70556C0001082C807138152952,2D0B=7A70556C0001082C807138152952,3633=7A70556C0001082C807115295256,0C18=7A70556C0008,01020218=7A70556C0008,0102302F=7A70556C100F295220,000106082C35=7A70556C100F295220,000106081E0B=7A70556C100F2952202C807115,3130=7A70556C100F29522002,000106080506=7A70556C100F29522001,2C2E330F=7A70556C100F29522001022C8071,010F=7A70556C100F295220010200,0435=7A70556C100F295280713815,032C200614=7A70556C100F295201,032C20122C=7A70556C100F29520102,032C203B39=7A706C550F297120,0F05=7A706C550F297102,032C200D25=7A706C550F19712001,616D2233=7A706C550F19712000010608,2626=7A6C70550F197120,01021A17=7A6C70550F197120,00010608262F=7A6C70550F1971202C29,000106083529=7A6C70550F19712002,616D000106082D08=7A6C70550F197120103800,0102341F=7A6C55700F197120,2C2E172B=082C38,7A7055000106030D27=082C38,7A70000106030827=08556C100F2C20,000106037A702803=08556C100F2C20,000106037A701013=08556C100F2C20,7A7000010603262B=08556C100F2C20,7A7000010603240D=08556C100F2C20,7A70000106033631=08556C100F2C20,7A70000106030431=08556C100F20,7A702C2E000106031D35=08100F552920,000106037A701335=08100F552920,000106037A700612=08100F55292038,000106037A70";
  LunarUtil.SHEN_SHA = [
    "{s.none}",
    "{sn.tianEn}",
    "{sn.mingFei}",
    "{sn.muCang}",
    "{sn.buJiang}",
    "{sn.siXiang}",
    "{sn.mingFeiDui}",
    "{sn.wuHe}",
    "{sn.sanHe}",
    "{sn.chuShen}",
    "{sn.yueDe}",
    "{sn.yueKong}",
    "{sn.yueDeHe}",
    "{sn.yueEn}",
    "{sn.shiYin}",
    "{sn.wuFu}",
    "{sn.shengQi}",
    "{sn.jinKui}",
    "{sn.xiangRi}",
    "{sn.yinDe}",
    "{sn.liuHe}",
    "{sn.yiHou}",
    "{sn.qingLong}",
    "{sn.xuShi}",
    "{sn.mingTang}",
    "{sn.wangRi}",
    "{sn.yaoAn}",
    "{sn.guanRi}",
    "{sn.jiQi}",
    "{sn.fuDe}",
    "{sn.liuYi}",
    "{sn.jinTang}",
    "{sn.baoGuang}",
    "{sn.minRi}",
    "{sn.linRi}",
    "{sn.tianMa}",
    "{sn.jingAn}",
    "{sn.puHu}",
    "{sn.yiMa}",
    "{sn.tianHou}",
    "{sn.yangDe}",
    "{sn.tianXi}",
    "{sn.tianYi}",
    "{sn.siMing}",
    "{sn.shengXin}",
    "{sn.yuYu}",
    "{sn.shouRi}",
    "{sn.shiDe}",
    "{sn.jieShen}",
    "{sn.shiYang}",
    "{sn.tianCang}",
    "{sn.tianWu}",
    "{sn.yuTang}",
    "{sn.fuSheng}",
    "{sn.tianDe}",
    "{sn.tianDeHe}",
    "{sn.tianYuan}",
    "{sn.tianShe}",
    "{sn.tianFu}",
    "{sn.yinShen}",
    "{sn.jieChu}",
    "{sn.wuXu}",
    "{sn.wuLi}",
    "{sn.chongRi}",
    "{sn.fuRi}",
    "{sn.xueZhi}",
    "{sn.tianZei}",
    "{sn.tuFu}",
    "{sn.youHuo}",
    "{sn.baiHu}",
    "{sn.xiaoHao}",
    "{sn.zhiSi}",
    "{sn.heKui}",
    "{sn.jieSha}",
    "{sn.yueSha}",
    "{sn.yueJian}",
    "{sn.wangWang}",
    "{sn.daShi}",
    "{sn.daBai}",
    "{sn.xianChi}",
    "{sn.yanDui}",
    "{sn.zhaoYao}",
    "{sn.jiuKan}",
    "{sn.jiuJiao}",
    "{sn.tianGang}",
    "{sn.siShen}",
    "{sn.yueHai}",
    "{sn.siQi}",
    "{sn.yuePo}",
    "{sn.daHao}",
    "{sn.tianLao}",
    "{sn.yuanWu}",
    "{sn.yueYan}",
    "{sn.yueXu}",
    "{sn.guiJi}",
    "{sn.xiaoShi}",
    "{sn.tianXing}",
    "{sn.zhuQue}",
    "{sn.jiuKong}",
    "{sn.tianLi}",
    "{sn.diHuo}",
    "{sn.fourHit}",
    "{sn.daSha}",
    "{sn.gouChen}",
    "{sn.baZhuan}",
    "{sn.zaiSha}",
    "{sn.tianHuo}",
    "{sn.xueJi}",
    "{sn.tuHu}",
    "{sn.yueXing}",
    "{sn.chuShuiLong}",
    "{sn.diNang}",
    "{sn.baFeng}",
    "{sn.siFei}",
    "{sn.siJi}",
    "{sn.siQiong}",
    "{sn.wuMu}",
    "{sn.yinCuo}",
    "{sn.siHao}",
    "{sn.yangCuo}",
    "{sn.guChen}",
    "{sn.xiaoHui}",
    "{sn.daHui}",
    "{sn.baLong}",
    "{sn.qiNiao}",
    "{sn.jiuHu}",
    "{sn.liuShe}",
    "{sn.tianGou}",
    "{sn.xingHen}",
    "{sn.liaoLi}",
    "{sn.suiBo}",
    "{sn.zhuZhen}",
    "{sn.sanSang}",
    "{sn.sanYin}",
    "{sn.yinDaoChongYang}",
    "{sn.yinWei}",
    "{sn.yinYangJiaoPo}",
    "{sn.yinYangJuCuo}",
    "{sn.yinYangJiChong}",
    "{sn.guiKu}",
    "{sn.danYin}",
    "{sn.jueYin}",
    "{sn.chunYang}",
    "{sn.yangCuoYinChong}",
    "{sn.qiFu}",
    "{sn.chengRi}",
    "{sn.guYang}",
    "{sn.jueYang}",
    "{sn.chunYin}",
    "{sn.daTui}",
    "{sn.siLi}",
    "{sn.yangPoYinChong}"
  ];
  LunarUtil.DAY_SHEN_SHA = [
    ";000002300F14156869717A3F;01001617495C40413C425D6A;0209000C041831031906054A5E6B4B5F;033500041A1B032C06054C4D4E60;04002D321C1D1E104F50615152;05111F53546C55433C3E;062E200721220D01566E44;070B2333242F45;08360A2526242F080157583D59;091234080162463C3D5A;0A270728292A5B6364653F79;0B0237130E2B4748727A3E66;0C09020C04300F0314150568696D;0D3504031617495C40413C6F425D6A;0E38183119064A5E6B4B5F;0F001A1B032C064C4D4E60;10002D321C1D1E104F50615152;110B00111F53546C55433C3E;12360A002E200721220D015644;13002333456D;142526242F080157583F3D59;15001234080162463C3D5A;16090004270728292A5B636465;17350204130E032B47483E66;1802300F14156869;19031617495C40413C425D6A;1A1831031906054A5E6B4B5F;1B0B1A1B032C06054C4D4E;1C360A2D321C1D1E104F50615152;1D111F53546C55433C3E;1E2E200721220D01563F44;1F23334573;20090C042526242F080157583D;2135041234080162463C3D5A;22270728292A5B636465;2302130E032B47483E66;2402300F0314150568696E;250B031617495C40413C425D6A;26360A18311906054A5E6B4B5F;271A1B2C06054C4D4E60;282D321C1D1E104F506151523F;29111F53546C55433C3E;2A090C042E200721220D015644;2B350423334567;2C2526242F0857583D59;2D001234080162463C3D5A;2E00270728292A5B63646574;2F0B0002130E032B47483E66;30360A0002300F141505686975;31001617495C40413C425D6A676D;3218311906054A5E6B4B3F675F76;331A1B2C06054C4D4E60;34090C042D321C1D1E104F50615152;353504111F53546C55433C6F3E;362E200721220D5644;3723334567;382526242F08015758703D6759;390B123408016246703C3D5A84;3A360A270728292A5B636465;3B02130E2B47483E66;",
    ";00090002272A536C4C4D4E41717A;0100300F3103233C6151523F66;020004180E032406150543405D;03000C041A1D340617054A5E6B4F50;04002D1B555F;050B112526321C2B3C42654B3E60;060A2E2014100547546246;0712070D161F566A;0822192F0148453D44;092C083301575868695B633C3D;0A0937131E495C6459;0B020721282903727A3F3E5A;0C020427032A05536C4C4D4E416D;0D0C04300F03233C6F61515266;0E38180E24061543405D;0F0B001A1D3406174A5E6B4F5078;100A002D1B555F;1100112526321C2B3C42654B3E60;12002E2014100147546246;130012070D161F566A6D;140922192F080148453D44;152C083301575868695B633C3F3D44;160413031E495C6459;17020C0407212829033E5A;1802272A536C4C4D4E41;190B300F3103233C61515266;1A0A180E032406150543405D;1B1A1D340617014A5E6B4F50;1C2D1B555F;1D112526321C2B3C42654B3E60;1E092E2014100147546246;1F12070D161F56736E6A3F;200422192F080148453D44;210C042C083301575868695B633C3D;22131E495C6459;230B0207212829033E5A;240A0227032A05536C4C4D4E41;25300F31233C61515266;26180E2406150543405D;271A1D340617054A5E6B4F50;28092D1B555F;29112526321C2B3C42654B3F3E60;2A042E2014100147546246;2B0C0412070D161F566A67;2C22192F0848453D44;2D0B002C083301575868695B633C3D85;2E0A0013031E495C6459;2F0002072128293E5A;300002272A05536C4C4D4E4175;3100300F31233C6151526E676D66;3209180E2406150543405D;331A1D340617054A5E6B4F503F76;34042D1B555F;350C04112526321C2B3C6F42654B3E60;362E20141047546246;370B12070D161F566A67;380A22192F08014845703D6744;392C083301575868695B63703C3D74;3A131E495C6459;3B02072128293E5A;",
    ";00000207282931032B717A6E5D59;01000314473C5A;020A000427182526300F1D16062A054F506A;03360B00041A1906055562464066;04002D2C154A5E6B6C733F788B;0512111B0E1E17483C3E;060C2E20321C016869655F;0753544960;08350907210D230810015B63564B3D77;091324081F014C4D4E453C423D;0A2203342F57586461515244;0B02032C4341727A3E;0C0A020407282931032B055D6D59;0D360B040314473C6F5A;0E3827182526300F1D16062A4F506A3F;0F001A19065562464066;10000C2D2C154A5E6B6C86;110012111B0E1E17483C3E;123509002E20321C0168696E655F;13005354495C6D60;1407210D230810015B63564B3D7F;1537130324081F014C4D4E453C423D;160A042203342F57586461515244;17360B0204033343413E;1802072829312B5D3F59;190314473C5A;1A0C27182526300F1D16062A054F506A;1B1A1906055562464066;1C35092D2C154A5E6B6C;1D12111B0E1E17483C3E;1E2E20321C016869655F;1F5354495C60;200A0407210D230810015B63564B3D80;21360B04130324081F014C4D4E453C423D;2222342F5758646151523F44;2302033343413E;24020C072829312B055D59;2514473C5A;26120927182526300F1D16062A054F506A;271A1906055562464066;282D2C154A5E6B6C76;2912111B0E1E17483C3E;2A0A042E20321C016869655F;2B360B045354495C6760;2C07210D2308105B63564B3F3D77;2D00130324081F014C4D4E453C423D;2E000C22342F57586461515244;2F00023343413E;3035090002072829312B05755D59;310014473C676D5A;3227182526300F1D16062A054F506A67;331A1906055562464066;340A042D2C154A5E6B6C;35360B0412111B0E1E17483C6F3E;362E20321C6869653F5F;375354495C6760;380C07210D230810015B6356704B3D677774;391324081F014C4D4E45703C423D;3A350922342F57586461515244;3B023343413E;",
    ";000A00220362463C44;010B00072128291D334F50645D;02360002230605534855423F59;03000212300F24060568695A;0400042E27342A495C403C8C;050C04184A5E6B3E66788D76;06091A1B2B15014C4D4E;07352D321C14175B636151526577;0811130E16080147546C433C6A3D5F;0920070D190801563D60;0A0A032C2F104541;0B0B252631031E1F57584B3E;0C362203056246717B3C3F6D44;0D072128291D334F50645D;0E020423065348554259;0F00020C0412300F240668696E5A;1009002E12342A495C403C;113500184A5E6B3E66;12001A1B2B15014C4D4E;13002D321C14175B63615152656D77;140A11130E0316080147546C433C6F6A3D5F;150B20070D03190801563D60;1636032C2F104541733F;17252631031E1F5758727B4B3E;1804220362463C44;190C04072128291D334F50645D;1A09022306055348554259;1B3502120D0F24060568695A;1C2E27342A495C403C;1D184A5E6B3E66;1E0A381A1B2B15014C4D4E;1F0B2D321C14175B63615152657F;20363711130E0316080147546C433C6A3F3D5F;2120070D03190801563D60;2204032C2F104541;230C042526311E1F57584B3E;2409220562463C44;2535072128291D334F50645D;26022306055348554259;270212300F24060568695A;280A2E27342A495C403C6F;290B184A5E6B3E66;2A361A1B2B15014C4D4E3F81;2B2D321C14175B6361515265678074;2C0411130E03160847546C433C6A3D5F;2D000C0420070D190801566E3D60;2E09002C2F104541;2F35002526311E1F57584B3E;300022056246703C44;3100072128291D334F50645D676D;320A02230605534855426759;330B02120D0F2406056869755A;34362E27342A495C403C3F;35184A5E6B3E6676;36041A1B2B154C4D4E81;370C042D321C14175B6361515265677774;380911130E16080147546C433C6A3D675F;393520070D190801563D60;3A2C2F104541;3B2526311E1F5758704B3E87;",
    ";00001D2F10575868694F503C;0100122B1F495C5564;0209000207222829140605655D44;03000216063305474C4D4E51526A4B3F;04000C042E300F193C6159;0504182C43403E5A;06271A1E2A014A5E6B6C5B6342;070B2D1B1366;080A112526321C0815013C3D;0920032308170153546246413D;0A07210D310324565F;0B0E033448453E60;0C091D2F1005575868694F50717B3C6D;0D122B1F495C553F;0E020C04072228291406655D44;0F000204160633474C4D4E51526A4B;10002E300F193C6159;110B00182C43403E5A;120A00271A1E2A014A5E6B6C5B6342;13002D1B13036D66;14112526321C030815013C6F3D;1520032308170153546246413D;160907210D31032456735F;170E344845727B3F3E60;180C041D2F10575868694F503C;1904122B1F495C5564;1A0207222829140605655D44;1B0B0216063305474C4D4E51526A4B;1C0A2E300F193C6159;1D182C43403E5A;1E38271A1E2A014A5E6B6C5B6342;1F2D1B130366;2009112526321C030815013C3D;21202308170153546246413F3D;220C0407210D3103565F;23040E3448453E60;241D2F1005575868694F503C;250B122B1F495C5564;260A0207222829140605655D44;270216063305474C4D4E51526A4B;282E300F193C6F616E59;29182C43403E5A;2A09271A1E2A014A5E6B6C5B63427988;2B372D1B133F6766;2C0C04112526321C0308153C3D;2D0004202308170153546246413D;2E0007210D3124565F;2F0B000E3448453E60;300A001D2F1005575868694F50703C89;3100122B1F495C5564676D;320207222829140605655D6744;330216063305474C4D4E7551526A4B;34092E300F193C6159;35182C43403F3E5A;360904271A1E2A4A5E6B6C5B634278;37042D1B136766;38112526321C0815013C3D67;390B202308170153546246413D;3A0A07210D3124566E5F;3B0E03344845703E60;",
    ";003509001E2F554C4D4E453C51525D5F;010057586C646160;0200020E06100543;0300020721282923061F0565;0400042E2224533C7344;05360B04182526300F34335B633F3E74;060A1A13016246404B59;070C2D2B4A5E6B5A;0827111B0314082A0148413C3D;0920321C310316080148413C3D;0A35090319154754495C42;0B12070D1D2C174F50563E;0C1E2F05554C4D4E45717B3C51525D6D5F;0D57586C646160;0E02040E061043;0F360B0002040721282923061F653F;100A002E2224533C44;11000C182526300F34335B633E;12001A1303016246404B59;13002D032B4A5E6B6D5A;14350927111B0314082A0148413C6F3D;1520321C310316080168696A3D66;1619154754495C426E;1712070D1D2C174F5056727B3E;18041E2F554C4D4E453C51525D5F;19360B0457586C64613F60;1A0A020E06100543;1B020C0721282923061F0565;1C2E2224533C44;1D182526300F34335B633E;1E3509381A1303016246404B59;1F2D032B4A5E6B5A;2027111B14082A0148413C3D;2120321C3116080168696A3D66;22040319154754495C42;23360B0412070D1D2C174F50563F3E;240A1E2F05554C4D4E453C51525D5F;250C57586C646160;26020E06100543;27020721282923061F0565;2835092E2224533C6F44;29182526300F34335B633E;2A1A13016246404B5982;2B2D2B4A5E6B675A76;2C0427111B0314082A48413C3D;2D360B000420321C3116080168696A3F3D66;2E0A0019154754495C42;2F000C12070D1D2C174F50563E;30001E2F05554C4D4E45703C51525D5F;310057586C6461676D608E;323509020E0610054367;33020721282923061F057565;342E2224533C6E44;35182526300F34335B633E7974;3637041A13036246404B5982;37360B042D2B4A5E6B3F675A76;380A27111B14082A0148413C3D67;390C20321C3116080168696A3D66;3A0319154754495C42;3B12070D1D2C174F5056703E;",
    ";0000302007210D341556;01000217455D;020A0025262B2F060557586C5F;030B001406056246603C8F;0436000207282916105B6364656A;0537130E191F47483E;0622300F2C0168693F44;07021E33495C40413C;08090C04184A5E423D59;093504121A1B0308014C4D4E51524B3D5A;0A02272D321C1D232A4F507E61;0B1124535455433E66;0C0A2E2007210D341505566D;0D0B0217455D;0E3625262B2F0657586C;0F00140662463C4260;10000207282916105B6364656A3F79;1100130E191F47483E;1209350C0422300F032C01686944;1335000204031E33495C40413C6D;1418310308014A5E6B3D59;15121A1B0308014C4D4E51524B3D5A;160A02272D321C1D232A4F507E61;170B1124535455433C6F6E3E66;18362E2007210D341556;190217455D;1A25262B060557586C3F5F;1B14060562463C4260;1C09020C0407282916105B6364656A;1D3504130E03191F47483E;1E22300F032C01686944;1F02031E495C40413C;200A183108014A5E6B3D59;210B121A1B08014C4D4E51524B3D5A;223602272D321C1D232A4F507E61;231124535455433C3E66;242E2007210D34150556717C3F;25021745735D;26090C0425262B2F060557586C5F;27350414060562463C4260;280207282916105B6364656A74;29130E03191F47483E;2A0A22300F2C01686944;2B0B021E33495C40413C6F67;2C36381831034A5E6B3D59;2D00121A1B08014C4D4E51524B3D5A;2E0002272D321C1D232A4F507E613F;2F00112453545543727C3C3E66;3009000C042E2007210D34150556;313500020417455D676D;3225262B2F060557586C70675F;331406056246703C426084;340A0207282916105B6364656A;350B130E191F47486E3E;363622300F032C7544;37021E33495C40413C67;38183108014A5E6B3F3D675976;39121A1B08014C4D4E51524B3D5A;3A09020C04272D321C1D232A4F507E61;3B35041124535455433C3E66;",
    ";000A002E27202C2A475462464B;010B0002070D1E5666;02002F06150548456E5D;0300061705575868695B633C;040002130323495C645F;0507212829249060;0609341001534C4D4E415152;070212300F31031F3C61423F;080418220E032B080143403D44;090C041A1D14080833014A5E6B6C4F503D;0A0A022D1B16556A59;0B0B112526321C193C653E5A;0C2E27202C2A05475462464B6D;0D02070D1E5666;0E2F061548455D;0F000617575868695B633C85;10090002371323495C645F;11000721282903243F3E60;12000403341001534C4D4E415152;1300020C0412300F31031F3C61426D;140A18220E032B080143403D44;150B1A1D140833014A5E6B6C4F503D;16022D1B16556A59;17112526321C193C6F653E5A;182E27202C2A475462464B;1902070D1E5666;1A092F06150548455D;1B061705575868695B633C3F79;1C0204130323495C645F;1D0C040721282903243E60;1E0A03341001534C4D4E415152;1F0B0227300F311F3C6142;2018220E2B080143406E3D44;211A1D140833014A5E6B6C4F503D;22022D1B16556A59;23112526321C193C653E5A;24092E27202C2A0547546246717C4B;2502070D1E56733F66;26042F06150548455D;270C04061705575868695B633C;280A02130323495C645F;290B07212829243E60;2A341001534C4D4E415152;2B0212300F311F3C6F614267;2C3818220E032B0843403D44;2D001A1D140833014A5E6B5B4F503D78;2E0900022D1B16556A59;2F00112526321C19727C3C653F3E5A;3000042E27202C2A05475462464B;3100020C04070D1E56676D66;320A2F0615054845705D67;330B061705575868695B63703C74;34021323495C645F;3507212829243E60;36033410534C4D4E41755152;370212300F311F3C614267;380918220E2B080143403D6744;391A1D140833014A5E6B6C4F503F3D76;3A02042D1B16556A59;3B0C04112526321C193C653E5A;",
    ";00002E20391C246869655D59;010002345354495C5A;023509002707210D062A055B6356515277;0300132B06054C4D4E453C66;04000203142F1557586473614B3F;0512161743416A3E;060C072829310319015F;07360B02032C476C3C6E60;080A04182526300F1D1E0810014F503D;09041A081F01556246403D;0A022D224A5E6B4486;0B111B0E2333483C423E;0C35092E20321C24056869655D6D59;0D02345354495C5A;0E2707210D062A5B635651523F77;0F00132B064C4D4E453C66;1000020C03142F15575864614B;11360B001203161743416A3E;120A0004072829310319015F;13000204032C476C3C6D60;14182526300F1D1E0810014F503D;151A081F01556246403D;163509022D224A5E6B44;17111B0E2333483C6F423E;182E20321C246869655D3F59;1902345354495C5A;1A0C2707210D062A055B635651527F;1B360B3713032B06054C4D4E453C66;1C0A020403142F15575864614B;1D041203161743416A3E;1E0728293119015F;1F022C476C3C60;203509182526300F1D1E08104F503D;211A081F01556246403D;22022D224A5E6B3F447891;23111B0E2333483C423E;240C2E20321C24056869717C655D59;25360B021C5354495C6E5A;260A042707210D062A055B6356515280;270413032B06054C4D4E453C66;2802142F15575864614B;2912161743416A3E;2A35090728293119015F;2B022C476C3C6F6760;2C38182526300F1D1E08104F503F3D;2D001A081F01556246403D;2E0002092D224A5E6B4476;2F360B00111B0E233348727C3C423E;300A00042E20321C24056869655D59;31000204345354495C676D5A;322707210D062A055B6356705152677774;33132B06054C4D4E45703C66;34350902142F15575864614B;3512161743416A3E;36072829310319753F5F;37022C476C3C6760;380C182526300F1D1E0810014F503D67;39360B1A081F01556246403D;3A0A02042D224A5E6B44;3B04111B0E2333483C423E;",
    ";00090038041A221B194C4D4E44;0135000C042D321C2C335B6361655D77;02002E11130E1E06054754433C59;03001220070D0605565A;0400272F2A454142;050B252631032357583E66;06360A0324150162463C;07072128291D34174F50644B;080208015348553F3D5F;0902300F2B080168693D60;0A09041410495C403C6F;0B35090418161F4A5E6B6C5152403E;0C1A221B19054C4D4E6D44;0D2D321C2C335B6361655D77;0E2E11130E1E064754433C6E59;0F0B351220070D0306565A;10360A0027032F2A454142;1100252631032357583E66;12000324150162463C3F;1300072128291D34174F50644B6D;1409020408015348553D5F;1535020C04300F2B080168693D60;161410495C403C;1718161F4A5E6B6C51526A3E;181A221B194C4D4E4481;190B0A2E11130E031E06054754433C59;1A360A2E11130E031E06054754433C59;1B1220070D030605565A;1C27032F2A454173423F;1D252631032357583E66;1E090424150162463C;1F350C04072128291D34174F50644B;200208015348553D5F;2102300F2B080168693D60;221410495C403C92;230B18161F4A5E6B6C51526A3E7893;24360A1A221B19054C4D4E44;252D321C2C335B6361655D7F;26372E11130E031E06054754433C3F59;271220070D030605565A;280904272F2A454142;29350C042526312357583E66;2A2415016246703C;2B072128291D34174F50644B67;2C02085348556E3D5F;2D090002300F2B080168693D60;2E360A001410495C403C;2F0018161F4A5E6B6C51526A3E;30001A221B19054C4D4E717D3F4481;31002D321C2C335B6361655D676D8074;3209042E11130E1E06054754433C6F6759;33350C042720070D0605565A;34272F2A454142;35252631235758703E6687;36241562463C;370B072128291D34174F50644B67;38360A023A015348553D675F;3902300F2B08016869753D60;3A1410495C403C3F;3B18161F4A5E6B6C727D51526A3E76;",
    ";0000380C041A23104A5E6B5B63;010004122D1B13241F838A;020A002E11252622321C3406053C5D44;030B00200306330553544641;040007210D312B5659;050E031448453E5A;060E1D162F2A01575868694F503C6A;0719495C556466;0809020728292C081501515242653D;09021E081701474C4D4E3F3D;0A0C04300F3C6F614B5F;0B041843403E60;0C0A1A2310054A5E6B5B636D;0D0B122D1B1303241F838A94;0E2E11252622321C34063C5D44;0F002003063353546C624641;100007210D31032B5659;11000E031448453E5A;120900271D162F2A01575868694F503C6A;130019495C55643F6D66;14020C040728292C081501515242653D;1502041E081701474C4D4E3D;160A300F3C614B5F;170B1843403E60;181A23104A456B5B6378;19122D1B1303241F9583;1A2E11252622321C033406053C5D44;1B200306330553546C6246416E;1C0907210D31032B567359;1D0E1448453F3E5A;1E0C04271D163B2A01575868694F503C6A;1F0419495C556466;200A020728292C081501515242653D;210B021E081701474C4D4E3D;22300F3C614B5F;231843403E60;241A2310054A5E425B63;25122D1B1303241F;26092E11252622321C033406053C5D44;272006330553546C6246413F;280C0407210D312B5659;29040E1448453E5A;2A0A271D162F2A01575868694F50703C6A89;2B0B19495C55646766;2C020728292C0815515242653D;2D00021E081701474C4D4E3D;2E00300F3C614B5F;2F001843403E60;3009001A2310054A5E6B5B63717D7988;310037122D1B13241F3F676D;320C042E11252622321C3406053C6F5D6744;33042006330553546C624641;340A07210D312B5659;350B0E03144845703E5A;36271D162F2A575868694F503C6A;3719495C55646766;38020728292C081501515242653D67;39021E081701474C4D4E756E3D;3A09300F3C614B5F;3B184340727D3F3E60;",
    ";000A003837041A1316624640425D6A5F;01360B00042D194A5E6B4B60;020009111B032C06100548413C;030020321C310310061F056869;0400224754495C7344;05070D1D334F505651523F3E;063509232F01554C4D4E453C59;070C24575864615A;0802270E34082A01433D;09020721282908016E653D66;0A0A042B15536C3C6F;0B360B0412182526300F14175B633E;0C1A13031605624640425D6A6D5F;0D2D03194A5E6B4B60;0E2E111B33061048413C;0F0020321C31031E061F68693F;1035090022034754495C44;11000C070D1D334F505651523E;1200232F01554C4D4E453C59;130024575864616D5A;140A0204270E0F082A01433D;15360B0204072128290801653D66;162B15536C3C;17121825260D0F14175B633E;181A1316624640425D6A5F82;192D03194A5E6B4B3F60;1A35092E111B032C061048413C;1B0C20321C31031E061F056869;1C224754495C44;1D07121D334F505651523E;1E0A04232F01554C4D4E453C59;1F360B0424575864615A;2002270E34082A01433D;2102072128290801653D66;222B15536C3C;2312182526300F14175B633F3E;2435091A13031605624640425D6A5F;250C2D03194A5E6B4B60;262E111B2C06100548413C;2720321C311E061F056869;280A04224746495C44;29360B04070D1D334F505651523E;2A232F01554C4D4E45703C59;2B2457586461675A96;2C02270E34082A433D;2D0002072128290801653F3D66;2E3509002B15536C3C;2F000C12182526300F14175B633E;30001A1316624640717D425D6A5F82;31002D194A5E6B4B676D6076;320A042E111B2C06100548413C6F67;33360B0420321C311E061F0568696E;3422034754495C44;35070D1D334F50567051523E;36232F554C4D4E453C59;3724575864613F675A;38350902270E34082A01433D67;39020C07212829080175653D66;3A2B15536C3C;3B12182526300F14175B63727D3E7974;"
  ];
  var Holiday = class _Holiday {
    constructor(day, name, work, target) {
      this._day = _Holiday._ymd(day);
      this._name = name;
      this._work = work;
      this._target = _Holiday._ymd(target);
    }
    static _ymd(s) {
      return s.indexOf("-") < 0 ? s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6) : s;
    }
    getDay() {
      return this._day;
    }
    setDay(value) {
      this._day = _Holiday._ymd(value);
    }
    getName() {
      return this._name;
    }
    setName(value) {
      this._name = value;
    }
    isWork() {
      return this._work;
    }
    setWork(value) {
      this._work = value;
    }
    getTarget() {
      return this._target;
    }
    setTarget(value) {
      this._target = _Holiday._ymd(value);
    }
    toString() {
      return this._day + " " + this._name + (this._work ? "\u8C03\u4F11" : "") + " " + this._target;
    }
  };
  var _HolidayUtil = class {
    static _padding(n) {
      return (n < 10 ? "0" : "") + n;
    }
    static _findForward(key) {
      const start = _HolidayUtil._DATA_IN_USE.indexOf(key);
      if (start < 0) {
        return null;
      }
      let right = _HolidayUtil._DATA_IN_USE.substring(start);
      const n = right.length % _HolidayUtil._SIZE;
      if (n > 0) {
        right = right.substring(n);
      }
      while (0 !== right.indexOf(key) && right.length >= _HolidayUtil._SIZE) {
        right = right.substring(_HolidayUtil._SIZE);
      }
      return right;
    }
    static _findBackward(key) {
      const start = _HolidayUtil._DATA_IN_USE.lastIndexOf(key);
      if (start < 0) {
        return null;
      }
      const keySize = key.length;
      let left = _HolidayUtil._DATA_IN_USE.substring(0, start + keySize);
      let size = left.length;
      const n = size % _HolidayUtil._SIZE;
      if (n > 0) {
        left = left.substring(0, size - n);
      }
      size = left.length;
      while (size - keySize !== left.lastIndexOf(key) && size >= _HolidayUtil._SIZE) {
        left = left.substring(0, size - _HolidayUtil._SIZE);
        size = left.length;
      }
      return left;
    }
    static _buildHolidayForward(s) {
      const day = s.substring(0, 8);
      const name = _HolidayUtil._NAMES_IN_USE[s.charCodeAt(8) - _HolidayUtil._ZERO];
      const work = s.charCodeAt(9) === _HolidayUtil._ZERO;
      const target = s.substring(10, 18);
      return new Holiday(day, name, work, target);
    }
    static _buildHolidayBackward(s) {
      const size = s.length;
      const day = s.substring(size - 18, size - 10);
      const name = _HolidayUtil._NAMES_IN_USE[s.charCodeAt(size - 10) - _HolidayUtil._ZERO];
      const work = s.charCodeAt(size - 9) === _HolidayUtil._ZERO;
      const target = s.substring(size - 8);
      return new Holiday(day, name, work, target);
    }
    static _findHolidaysForward(key) {
      const l = [];
      let s = _HolidayUtil._findForward(key);
      if (null == s) {
        return l;
      }
      while (0 === s.indexOf(key)) {
        l.push(_HolidayUtil._buildHolidayForward(s));
        s = s.substring(_HolidayUtil._SIZE);
      }
      return l;
    }
    static _findHolidaysBackward(key) {
      const l = [];
      let s = _HolidayUtil._findBackward(key);
      if (null == s) {
        return l;
      }
      let size = s.length;
      const keySize = key.length;
      while (size - keySize === s.lastIndexOf(key)) {
        l.push(_HolidayUtil._buildHolidayBackward(s));
        s = s.substring(0, size - _HolidayUtil._SIZE);
        size = s.length;
      }
      l.reverse();
      return l;
    }
    static getHoliday(yearOrYmd, month = 0, day = 0) {
      const l = month == 0 || day == 0 ? _HolidayUtil._findHolidaysForward((yearOrYmd + "").replace(/-/g, "")) : _HolidayUtil._findHolidaysForward(yearOrYmd + _HolidayUtil._padding(month) + _HolidayUtil._padding(day));
      return l.length < 1 ? null : l[0];
    }
    static getHolidays(yearOrYmd, month = 0) {
      if (month == 0) {
        return _HolidayUtil._findHolidaysForward((yearOrYmd + "").replace(/-/g, ""));
      }
      return _HolidayUtil._findHolidaysForward(yearOrYmd + _HolidayUtil._padding(month));
    }
    static getHolidaysByTarget(yearOrYmd, month = 0) {
      if (month == 0) {
        return _HolidayUtil._findHolidaysBackward((yearOrYmd + "").replace(/-/g, ""));
      }
      return _HolidayUtil._findHolidaysBackward(yearOrYmd + _HolidayUtil._padding(month));
    }
    static _fixNames(names) {
      if (names) {
        _HolidayUtil._NAMES_IN_USE = names;
      }
    }
    static _fixData(data) {
      if (!data) {
        return;
      }
      const append = [];
      while (data.length >= _HolidayUtil._SIZE) {
        const segment = data.substring(0, _HolidayUtil._SIZE);
        const day = segment.substring(0, 8);
        const remove = _HolidayUtil._TAG_REMOVE == segment.substring(8, 9);
        const holiday = _HolidayUtil.getHoliday(day);
        if (!holiday) {
          if (!remove) {
            append.push(segment);
          }
        } else {
          let nameIndex = -1;
          for (let i = 0, j = _HolidayUtil._NAMES_IN_USE.length; i < j; i++) {
            if (_HolidayUtil._NAMES_IN_USE[i] === holiday.getName()) {
              nameIndex = i;
              break;
            }
          }
          if (nameIndex > -1) {
            const old = day + String.fromCharCode(nameIndex + _HolidayUtil._ZERO) + (holiday.isWork() ? "0" : "1") + holiday.getTarget().replace(/-/g, "");
            _HolidayUtil._DATA_IN_USE = _HolidayUtil._DATA_IN_USE.replace(new RegExp(old, "g"), remove ? "" : segment);
          }
        }
        data = data.substring(_HolidayUtil._SIZE);
      }
      if (append.length > 0) {
        _HolidayUtil._DATA_IN_USE += append.join("");
      }
    }
    static fix(a, b) {
      if (!b) {
        if (Array.isArray(a)) {
          _HolidayUtil._fixNames(a);
        } else {
          _HolidayUtil._fixData(a);
        }
      } else {
        if (Array.isArray(a)) {
          _HolidayUtil._fixNames(a);
        }
        _HolidayUtil._fixData(b);
      }
    }
  };
  var HolidayUtil = _HolidayUtil;
  HolidayUtil.NAMES = ["\u5143\u65E6\u8282", "\u6625\u8282", "\u6E05\u660E\u8282", "\u52B3\u52A8\u8282", "\u7AEF\u5348\u8282", "\u4E2D\u79CB\u8282", "\u56FD\u5E86\u8282", "\u56FD\u5E86\u4E2D\u79CB", "\u6297\u6218\u80DC\u5229\u65E5"];
  HolidayUtil.DATA = "200112290020020101200112300020020101200201010120020101200201020120020101200201030120020101200202091020020212200202101020020212200202121120020212200202131120020212200202141120020212200202151120020212200202161120020212200202171120020212200202181120020212200204273020020501200204283020020501200205013120020501200205023120020501200205033120020501200205043120020501200205053120020501200205063120020501200205073120020501200209286020021001200209296020021001200210016120021001200210026120021001200210036120021001200210046120021001200210056120021001200210066120021001200210076120021001200301010120030101200302011120030201200302021120030201200302031120030201200302041120030201200302051120030201200302061120030201200302071120030201200302081020030201200302091020030201200304263020030501200304273020030501200305013120030501200305023120030501200305033120030501200305043120030501200305053120030501200305063120030501200305073120030501200309276020031001200309286020031001200310016120031001200310026120031001200310036120031001200310046120031001200310056120031001200310066120031001200310076120031001200401010120040101200401171020040122200401181020040122200401221120040122200401231120040122200401241120040122200401251120040122200401261120040122200401271120040122200401281120040122200405013120040501200405023120040501200405033120040501200405043120040501200405053120040501200405063120040501200405073120040501200405083020040501200405093020040501200410016120041001200410026120041001200410036120041001200410046120041001200410056120041001200410066120041001200410076120041001200410096020041001200410106020041001200501010120050101200501020120050101200501030120050101200502051020050209200502061020050209200502091120050209200502101120050209200502111120050209200502121120050209200502131120050209200502141120050209200502151120050209200504303020050501200505013120050501200505023120050501200505033120050501200505043120050501200505053120050501200505063120050501200505073120050501200505083020050501200510016120051001200510026120051001200510036120051001200510046120051001200510056120051001200510066120051001200510076120051001200510086020051001200510096020051001200512310020060101200601010120060101200601020120060101200601030120060101200601281020060129200601291120060129200601301120060129200601311120060129200602011120060129200602021120060129200602031120060129200602041120060129200602051020060129200604293020060501200604303020060501200605013120060501200605023120060501200605033120060501200605043120060501200605053120060501200605063120060501200605073120060501200609306020061001200610016120061001200610026120061001200610036120061001200610046120061001200610056120061001200610066120061001200610076120061001200610086020061001200612300020070101200612310020070101200701010120070101200701020120070101200701030120070101200702171020070218200702181120070218200702191120070218200702201120070218200702211120070218200702221120070218200702231120070218200702241120070218200702251020070218200704283020070501200704293020070501200705013120070501200705023120070501200705033120070501200705043120070501200705053120070501200705063120070501200705073120070501200709296020071001200709306020071001200710016120071001200710026120071001200710036120071001200710046120071001200710056120071001200710066120071001200710076120071001200712290020080101200712300120080101200712310120080101200801010120080101200802021020080206200802031020080206200802061120080206200802071120080206200802081120080206200802091120080206200802101120080206200802111120080206200802121120080206200804042120080404200804052120080404200804062120080404200805013120080501200805023120080501200805033120080501200805043020080501200806074120080608200806084120080608200806094120080608200809135120080914200809145120080914200809155120080914200809276020081001200809286020081001200809296120081001200809306120081001200810016120081001200810026120081001200810036120081001200810046120081001200810056120081001200901010120090101200901020120090101200901030120090101200901040020090101200901241020090125200901251120090125200901261120090125200901271120090125200901281120090125200901291120090125200901301120090125200901311120090125200902011020090125200904042120090404200904052120090404200904062120090404200905013120090501200905023120090501200905033120090501200905284120090528200905294120090528200905304120090528200905314020090528200909276020091001200910016120091001200910026120091001200910036120091001200910046120091001200910055120091003200910065120091003200910075120091003200910085120091003200910105020091003201001010120100101201001020120100101201001030120100101201002131120100213201002141120100213201002151120100213201002161120100213201002171120100213201002181120100213201002191120100213201002201020100213201002211020100213201004032120100405201004042120100405201004052120100405201005013120100501201005023120100501201005033120100501201006124020100616201006134020100616201006144120100616201006154120100616201006164120100616201009195020100922201009225120100922201009235120100922201009245120100922201009255020100922201009266020101001201010016120101001201010026120101001201010036120101001201010046120101001201010056120101001201010066120101001201010076120101001201010096020101001201101010120110101201101020120110101201101030120110101201101301020110203201102021120110203201102031120110203201102041120110203201102051120110203201102061120110203201102071120110203201102081120110203201102121020110203201104022020110405201104032120110405201104042120110405201104052120110405201104303120110501201105013120110501201105023120110501201106044120110606201106054120110606201106064120110606201109105120110912201109115120110912201109125120110912201110016120111001201110026120111001201110036120111001201110046120111001201110056120111001201110066120111001201110076120111001201110086020111001201110096020111001201112310020120101201201010120120101201201020120120101201201030120120101201201211020120123201201221120120123201201231120120123201201241120120123201201251120120123201201261120120123201201271120120123201201281120120123201201291020120123201203312020120404201204012020120404201204022120120404201204032120120404201204042120120404201204283020120501201204293120120501201204303120120501201205013120120501201205023020120501201206224120120623201206234120120623201206244120120623201209295020120930201209305120120930201210016120121001201210026120121001201210036120121001201210046120121001201210056120121001201210066120121001201210076120121001201210086020121001201301010120130101201301020120130101201301030120130101201301050020130101201301060020130101201302091120130210201302101120130210201302111120130210201302121120130210201302131120130210201302141120130210201302151120130210201302161020130210201302171020130210201304042120130404201304052120130404201304062120130404201304273020130501201304283020130501201304293120130501201304303120130501201305013120130501201306084020130612201306094020130612201306104120130612201306114120130612201306124120130612201309195120130919201309205120130919201309215120130919201309225020130919201309296020131001201310016120131001201310026120131001201310036120131001201310046120131001201310056120131001201310066120131001201310076120131001201401010120140101201401261020140131201401311120140131201402011120140131201402021120140131201402031120140131201402041120140131201402051120140131201402061120140131201402081020140131201404052120140405201404062120140405201404072120140405201405013120140501201405023120140501201405033120140501201405043020140501201405314120140602201406014120140602201406024120140602201409065120140908201409075120140908201409085120140908201409286020141001201410016120141001201410026120141001201410036120141001201410046120141004201410056120141001201410066120141001201410076120141001201410116020141001201501010120150101201501020120150101201501030120150101201501040020150101201502151020150219201502181120150219201502191120150219201502201120150219201502211120150219201502221120150219201502231120150219201502241120150219201502281020150219201504042120150405201504052120150405201504062120150405201505013120150501201505023120150501201505033120150501201506204120150620201506214120150620201506224120150620201509038120150903201509048120150903201509058120150903201509068020150903201509265120150927201509275120150927201510016120151001201510026120151001201510036120151001201510046120151004201510056120151001201510066120151001201510076120151001201510106020151001201601010120160101201601020120160101201601030120160101201602061020160208201602071120160208201602081120160208201602091120160208201602101120160208201602111120160208201602121120160208201602131120160208201602141020160208201604022120160404201604032120160404201604042120160404201604303120160501201605013120160501201605023120160501201606094120160609201606104120160609201606114120160609201606124020160609201609155120160915201609165120160915201609175120160915201609185020160915201610016120161001201610026120161001201610036120161001201610046120161001201610056120161001201610066120161001201610076120161001201610086020161001201610096020161001201612310120170101201701010120170101201701020120170101201701221020170128201701271120170128201701281120170128201701291120170128201701301120170128201701311120170128201702011120170128201702021120170128201702041020170128201704012020170404201704022120170404201704032120170404201704042120170404201704293120170501201704303120170501201705013120170501201705274020170530201705284120170530201705294120170530201705304120170530201709306020171001201710016120171001201710026120171001201710036120171001201710045120171004201710056120171001201710066120171001201710076120171001201710086120171001201712300120180101201712310120180101201801010120180101201802111020180216201802151120180216201802161120180216201802171120180216201802181120180216201802191120180216201802201120180216201802211120180216201802241020180216201804052120180405201804062120180405201804072120180405201804082020180405201804283020180501201804293120180501201804303120180501201805013120180501201806164120180618201806174120180618201806184120180618201809225120180924201809235120180924201809245120180924201809296020181001201809306020181001201810016120181001201810026120181001201810036120181001201810046120181001201810056120181001201810066120181001201810076120181001201812290020190101201812300120190101201812310120190101201901010120190101201902021020190205201902031020190205201902041120190205201902051120190205201902061120190205201902071120190205201902081120190205201902091120190205201902101120190205201904052120190405201904062120190405201904072120190405201904283020190501201905013120190501201905023120190501201905033120190501201905043120190501201905053020190501201906074120190607201906084120190607201906094120190607201909135120190913201909145120190913201909155120190913201909296020191001201910016120191001201910026120191001201910036120191001201910046120191001201910056120191001201910066120191001201910076120191001201910126020191001202001010120200101202001191020200125202001241120200125202001251120200125202001261120200125202001271120200125202001281120200125202001291120200125202001301120200125202001311120200125202002011120200125202002021120200125202004042120200404202004052120200404202004062120200404202004263020200501202005013120200501202005023120200501202005033120200501202005043120200501202005053120200501202005093020200501202006254120200625202006264120200625202006274120200625202006284020200625202009277020201001202010017120201001202010026120201001202010036120201001202010046120201001202010056120201001202010066120201001202010076120201001202010086120201001202010106020201001202101010120210101202101020120210101202101030120210101202102071020210212202102111120210212202102121120210212202102131120210212202102141120210212202102151120210212202102161120210212202102171120210212202102201020210212202104032120210404202104042120210404202104052120210404202104253020210501202105013120210501202105023120210501202105033120210501202105043120210501202105053120210501202105083020210501202106124120210614202106134120210614202106144120210614202109185020210921202109195120210921202109205120210921202109215120210921202109266020211001202110016120211001202110026120211001202110036120211001202110046120211001202110056120211001202110066120211001202110076120211001202110096020211001202201010120220101202201020120220101202201030120220101202201291020220201202201301020220201202201311120220201202202011120220201202202021120220201202202031120220201202202041120220201202202051120220201202202061120220201202204022020220405202204032120220405202204042120220405202204052120220405202204243020220501202204303120220501202205013120220501202205023120220501202205033120220501202205043120220501202205073020220501202206034120220603202206044120220603202206054120220603202209105120220910202209115120220910202209125120220910202210016120221001202210026120221001202210036120221001202210046120221001202210056120221001202210066120221001202210076120221001202210086020221001202210096020221001202212310120230101202301010120230101202301020120230101202301211120230122202301221120230122202301231120230122202301241120230122202301251120230122202301261120230122202301271120230122202301281020230122202301291020230122202304052120230405202304233020230501202304293120230501202304303120230501202305013120230501202305023120230501202305033120230501202305063020230501202306224120230622202306234120230622202306244120230622202306254020230622202309295120230929202309306120231001202310016120231001202310026120231001202310036120231001202310046120231001202310056120231001202310066120231001202310076020231001202310086020231001202312300120240101202312310120240101202401010120240101202402041020240210202402101120240210202402111120240210202402121120240210202402131120240210202402141120240210202402151120240210202402161120240210202402171120240210202402181020240210202404042120240404202404052120240404202404062120240404202404072020240404202404283020240501202405013120240501202405023120240501202405033120240501202405043120240501202405053120240501202405113020240501202406084120240610202406094120240610202406104120240610202409145020240917202409155120240917202409165120240917202409175120240917202409296020241001202410016120241001202410026120241001202410036120241001202410046120241001202410056120241001202410066120241001202410076120241001202410126020241001202501010120250101202501261020250129202501281120250129202501291120250129202501301120250129202501311120250129202502011120250129202502021120250129202502031120250129202502041120250129202502081020250129202504042120250404202504052120250404202504062120250404202504273020250501202505013120250501202505023120250501202505033120250501202505043120250501202505053120250501202505314120250531202506014120250531202506024120250531202509287020251001202510017120251001202510027120251001202510037120251001202510047120251001202510057120251001202510067120251001202510077120251001202510087120251001202510117020251001202601010120260101202601020120260101202601030120260101202601040020260101202602141020260217202602151120260217202602161120260217202602171120260217202602181120260217202602191120260217202602201120260217202602211120260217202602221120260217202602231120260217202602281020260217202604042120260405202604052120260405202604062120260405202605013120260501202605023120260501202605033120260501202605043120260501202605053120260501202605093020260501202606194120260619202606204120260619202606214120260619202609206020261001202609255120260925202609265120260925202609275120260925202610016120261001202610026120261001202610036120261001202610046120261001202610056120261001202610066120261001202610076120261001202610106020261001";
  HolidayUtil._SIZE = 18;
  HolidayUtil._ZERO = "0".charCodeAt(0);
  HolidayUtil._TAG_REMOVE = "~";
  HolidayUtil._NAMES_IN_USE = _HolidayUtil.NAMES;
  HolidayUtil._DATA_IN_USE = _HolidayUtil.DATA;
  var JieQi = class {
    constructor(name, solar) {
      let jie = false, qi = false;
      for (let i = 0, j = LunarUtil.JIE_QI.length; i < j; i++) {
        if (LunarUtil.JIE_QI[i] === name) {
          if (i % 2 == 0) {
            qi = true;
          } else {
            jie = true;
          }
          break;
        }
      }
      this._name = name;
      this._solar = solar;
      this._jie = jie;
      this._qi = qi;
    }
    getName() {
      return this._name;
    }
    getSolar() {
      return this._solar;
    }
    setName(name) {
      this._name = name;
    }
    setSolar(solar) {
      this._solar = solar;
    }
    isJie() {
      return this._jie;
    }
    isQi() {
      return this._qi;
    }
    toString() {
      return this.getName();
    }
  };
  var LiuYue = class {
    constructor(liuNian, index) {
      this._liuNian = liuNian;
      this._index = index;
    }
    getIndex() {
      return this._index;
    }
    getMonthInChinese() {
      return LunarUtil.MONTH[this._index + 1];
    }
    getGanZhi() {
      const yearGanIndex = LunarUtil.find(this._liuNian.getGanZhi(), LunarUtil.GAN).index - 1;
      const offset = [2, 4, 6, 8, 0][yearGanIndex % 5];
      const gan = LunarUtil.GAN[(this._index + offset) % 10 + 1];
      const zhi = LunarUtil.ZHI[(this._index + LunarUtil.BASE_MONTH_ZHI_INDEX) % 12 + 1];
      return gan + zhi;
    }
    getXun() {
      return LunarUtil.getXun(this.getGanZhi());
    }
    getXunKong() {
      return LunarUtil.getXunKong(this.getGanZhi());
    }
  };
  var TaoFestival = class {
    constructor(name, remark = "") {
      this._name = name;
      this._remark = remark;
    }
    getName() {
      return this._name;
    }
    getRemark() {
      return this._remark;
    }
    toString() {
      return this._name;
    }
    toFullString() {
      const l = [this._name];
      if (this._remark) {
        l.push("[" + this._remark + "]");
      }
      return l.join("");
    }
  };
  var TaoUtil = class {
  };
  TaoUtil.SAN_HUI = ["1-7", "7-7", "10-15"];
  TaoUtil.SAN_YUAN = ["1-15", "7-15", "10-15"];
  TaoUtil.WU_LA = ["1-1", "5-5", "7-7", "10-1", "12-8"];
  TaoUtil.AN_WU = ["{dz.wei}", "{dz.xu}", "{dz.chen}", "{dz.yin}", "{dz.wu}", "{dz.zi}", "{dz.you}", "{dz.shen}", "{dz.si}", "{dz.hai}", "{dz.mao}", "{dz.chou}"];
  TaoUtil.BA_HUI = {
    "{jz.bingWu}": "\u5929\u4F1A",
    "{jz.renWu}": "\u5730\u4F1A",
    "{jz.renZi}": "\u4EBA\u4F1A",
    "{jz.gengWu}": "\u65E5\u4F1A",
    "{jz.gengShen}": "\u6708\u4F1A",
    "{jz.xinYou}": "\u661F\u8FB0\u4F1A",
    "{jz.jiaChen}": "\u4E94\u884C\u4F1A",
    "{jz.jiaXu}": "\u56DB\u65F6\u4F1A"
  };
  TaoUtil.BA_JIE = {
    "{jq.liChun}": "\u4E1C\u5317\u65B9\u5EA6\u4ED9\u4E0A\u5723\u5929\u5C0A\u540C\u68B5\u7081\u59CB\u9752\u5929\u541B\u4E0B\u964D",
    "{jq.chunFen}": "\u4E1C\u65B9\u7389\u5B9D\u661F\u4E0A\u5929\u5C0A\u540C\u9752\u5E1D\u4E5D\u7081\u5929\u541B\u4E0B\u964D",
    "{jq.liXia}": "\u4E1C\u5357\u65B9\u597D\u751F\u5EA6\u547D\u5929\u5C0A\u540C\u68B5\u7081\u59CB\u4E39\u5929\u541B\u4E0B\u964D",
    "{jq.xiaZhi}": "\u5357\u65B9\u7384\u771F\u4E07\u798F\u5929\u5C0A\u540C\u8D64\u5E1D\u4E09\u7081\u5929\u541B\u4E0B\u964D",
    "{jq.liQiu}": "\u897F\u5357\u65B9\u592A\u7075\u865A\u7687\u5929\u5C0A\u540C\u68B5\u7081\u59CB\u7D20\u5929\u541B\u4E0B\u964D",
    "{jq.qiuFen}": "\u897F\u65B9\u592A\u5999\u81F3\u6781\u5929\u5C0A\u540C\u767D\u5E1D\u4E03\u7081\u5929\u541B\u4E0B\u964D",
    "{jq.liDong}": "\u897F\u5317\u65B9\u65E0\u91CF\u592A\u534E\u5929\u5C0A\u540C\u68B5\u7081\u59CB\u7384\u5929\u541B\u4E0B\u964D",
    "{jq.dongZhi}": "\u5317\u65B9\u7384\u4E0A\u7389\u5BB8\u5929\u5C0A\u540C\u9ED1\u5E1D\u4E94\u7081\u5929\u541B\u4E0B\u964D"
  };
  TaoUtil.FESTIVAL = {
    "1-1": [new TaoFestival("\u5929\u814A\u4E4B\u8FB0", "\u5929\u814A\uFF0C\u6B64\u65E5\u4E94\u5E1D\u4F1A\u4E8E\u4E1C\u65B9\u4E5D\u7081\u9752\u5929")],
    "1-3": [new TaoFestival("\u90DD\u771F\u4EBA\u5723\u8BDE"), new TaoFestival("\u5B59\u771F\u4EBA\u5723\u8BDE")],
    "1-5": [new TaoFestival("\u5B59\u7956\u6E05\u9759\u5143\u541B\u8BDE")],
    "1-7": [new TaoFestival("\u4E3E\u8FC1\u8D4F\u4F1A", "\u6B64\u65E5\u4E0A\u5143\u8D50\u798F\uFF0C\u5929\u5B98\u540C\u5730\u6C34\u4E8C\u5B98\u8003\u6821\u7F6A\u798F")],
    "1-9": [new TaoFestival("\u7389\u7687\u4E0A\u5E1D\u5723\u8BDE")],
    "1-13": [new TaoFestival("\u5173\u5723\u5E1D\u541B\u98DE\u5347")],
    "1-15": [new TaoFestival("\u4E0A\u5143\u5929\u5B98\u5723\u8BDE"), new TaoFestival("\u8001\u7956\u5929\u5E08\u5723\u8BDE")],
    "1-19": [new TaoFestival("\u957F\u6625\u90B1\u771F\u4EBA(\u90B1\u5904\u673A)\u5723\u8BDE")],
    "1-28": [new TaoFestival("\u8BB8\u771F\u541B(\u8BB8\u900A\u5929\u5E08)\u5723\u8BDE")],
    "2-1": [new TaoFestival("\u52FE\u9648\u5929\u7687\u5927\u5E1D\u5723\u8BDE"), new TaoFestival("\u957F\u6625\u5218\u771F\u4EBA(\u5218\u6E0A\u7136)\u5723\u8BDE")],
    "2-2": [new TaoFestival("\u571F\u5730\u6B63\u795E\u8BDE"), new TaoFestival("\u59DC\u592A\u516C\u5723\u8BDE")],
    "2-3": [new TaoFestival("\u6587\u660C\u6893\u6F7C\u5E1D\u541B\u5723\u8BDE")],
    "2-6": [new TaoFestival("\u4E1C\u534E\u5E1D\u541B\u5723\u8BDE")],
    "2-13": [new TaoFestival("\u5EA6\u4EBA\u65E0\u91CF\u845B\u771F\u541B\u5723\u8BDE")],
    "2-15": [new TaoFestival("\u592A\u6E05\u9053\u5FB7\u5929\u5C0A(\u592A\u4E0A\u8001\u541B)\u5723\u8BDE")],
    "2-19": [new TaoFestival("\u6148\u822A\u771F\u4EBA\u5723\u8BDE")],
    "3-1": [new TaoFestival("\u8C2D\u7956(\u8C2D\u5904\u7AEF)\u957F\u771F\u771F\u4EBA\u5723\u8BDE")],
    "3-3": [new TaoFestival("\u7384\u5929\u4E0A\u5E1D\u5723\u8BDE")],
    "3-6": [new TaoFestival("\u773C\u5149\u5A18\u5A18\u5723\u8BDE")],
    "3-15": [new TaoFestival("\u5929\u5E08\u5F20\u5927\u771F\u4EBA\u5723\u8BDE"), new TaoFestival("\u8D22\u795E\u8D75\u516C\u5143\u5E05\u5723\u8BDE")],
    "3-16": [new TaoFestival("\u4E09\u8305\u771F\u541B\u5F97\u9053\u4E4B\u8FB0"), new TaoFestival("\u4E2D\u5CB3\u5927\u5E1D\u5723\u8BDE")],
    "3-18": [new TaoFestival("\u738B\u7956(\u738B\u5904\u4E00)\u7389\u9633\u771F\u4EBA\u5723\u8BDE"), new TaoFestival("\u540E\u571F\u5A18\u5A18\u5723\u8BDE")],
    "3-19": [new TaoFestival("\u592A\u9633\u661F\u541B\u5723\u8BDE")],
    "3-20": [new TaoFestival("\u5B50\u5B59\u5A18\u5A18\u5723\u8BDE")],
    "3-23": [new TaoFestival("\u5929\u540E\u5988\u7956\u5723\u8BDE")],
    "3-26": [new TaoFestival("\u9B3C\u8C37\u5148\u5E08\u8BDE")],
    "3-28": [new TaoFestival("\u4E1C\u5CB3\u5927\u5E1D\u5723\u8BDE")],
    "4-1": [new TaoFestival("\u957F\u751F\u8C2D\u771F\u541B\u6210\u9053\u4E4B\u8FB0")],
    "4-10": [new TaoFestival("\u4F55\u4ED9\u59D1\u5723\u8BDE")],
    "4-14": [new TaoFestival("\u5415\u7956\u7EAF\u9633\u7956\u5E08\u5723\u8BDE")],
    "4-15": [new TaoFestival("\u949F\u79BB\u7956\u5E08\u5723\u8BDE")],
    "4-18": [new TaoFestival("\u5317\u6781\u7D2B\u5FAE\u5927\u5E1D\u5723\u8BDE"), new TaoFestival("\u6CF0\u5C71\u5723\u6BCD\u78A7\u971E\u5143\u541B\u8BDE"), new TaoFestival("\u534E\u4F57\u795E\u533B\u5148\u5E08\u8BDE")],
    "4-20": [new TaoFestival("\u773C\u5149\u5723\u6BCD\u5A18\u5A18\u8BDE")],
    "4-28": [new TaoFestival("\u795E\u519C\u5148\u5E1D\u8BDE")],
    "5-1": [new TaoFestival("\u5357\u6781\u957F\u751F\u5927\u5E1D\u5723\u8BDE")],
    "5-5": [new TaoFestival("\u5730\u814A\u4E4B\u8FB0", "\u5730\u814A\uFF0C\u6B64\u65E5\u4E94\u5E1D\u4F1A\u4E8E\u5357\u65B9\u4E09\u7081\u4E39\u5929"), new TaoFestival("\u5357\u65B9\u96F7\u7956\u5723\u8BDE"), new TaoFestival("\u5730\u7957\u6E29\u5143\u5E05\u5723\u8BDE"), new TaoFestival("\u96F7\u9706\u9093\u5929\u541B\u5723\u8BDE")],
    "5-11": [new TaoFestival("\u57CE\u968D\u7237\u5723\u8BDE")],
    "5-13": [new TaoFestival("\u5173\u5723\u5E1D\u541B\u964D\u795E"), new TaoFestival("\u5173\u5E73\u592A\u5B50\u5723\u8BDE")],
    "5-18": [new TaoFestival("\u5F20\u5929\u5E08\u5723\u8BDE")],
    "5-20": [new TaoFestival("\u9A6C\u7956\u4E39\u9633\u771F\u4EBA\u5723\u8BDE")],
    "5-29": [new TaoFestival("\u7D2B\u9752\u767D\u7956\u5E08\u5723\u8BDE")],
    "6-1": [new TaoFestival("\u5357\u6597\u661F\u541B\u4E0B\u964D")],
    "6-2": [new TaoFestival("\u5357\u6597\u661F\u541B\u4E0B\u964D")],
    "6-3": [new TaoFestival("\u5357\u6597\u661F\u541B\u4E0B\u964D")],
    "6-4": [new TaoFestival("\u5357\u6597\u661F\u541B\u4E0B\u964D")],
    "6-5": [new TaoFestival("\u5357\u6597\u661F\u541B\u4E0B\u964D")],
    "6-6": [new TaoFestival("\u5357\u6597\u661F\u541B\u4E0B\u964D")],
    "6-10": [new TaoFestival("\u5218\u6D77\u87FE\u7956\u5E08\u5723\u8BDE")],
    "6-15": [new TaoFestival("\u7075\u5B98\u738B\u5929\u541B\u5723\u8BDE")],
    "6-19": [new TaoFestival("\u6148\u822A(\u89C2\u97F3)\u6210\u9053\u65E5")],
    "6-23": [new TaoFestival("\u706B\u795E\u5723\u8BDE")],
    "6-24": [new TaoFestival("\u5357\u6781\u5927\u5E1D\u4E2D\u65B9\u96F7\u7956\u5723\u8BDE"), new TaoFestival("\u5173\u5723\u5E1D\u541B\u5723\u8BDE")],
    "6-26": [new TaoFestival("\u4E8C\u90CE\u771F\u541B\u5723\u8BDE")],
    "7-7": [new TaoFestival("\u9053\u5FB7\u814A\u4E4B\u8FB0", "\u9053\u5FB7\u814A\uFF0C\u6B64\u65E5\u4E94\u5E1D\u4F1A\u4E8E\u897F\u65B9\u4E03\u7081\u7D20\u5929"), new TaoFestival("\u5E86\u751F\u4E2D\u4F1A", "\u6B64\u65E5\u4E2D\u5143\u8D66\u7F6A\uFF0C\u5730\u5B98\u540C\u5929\u6C34\u4E8C\u5B98\u8003\u6821\u7F6A\u798F")],
    "7-12": [new TaoFestival("\u897F\u65B9\u96F7\u7956\u5723\u8BDE")],
    "7-15": [new TaoFestival("\u4E2D\u5143\u5730\u5B98\u5927\u5E1D\u5723\u8BDE")],
    "7-18": [new TaoFestival("\u738B\u6BCD\u5A18\u5A18\u5723\u8BDE")],
    "7-20": [new TaoFestival("\u5218\u7956(\u5218\u5904\u7384)\u957F\u751F\u771F\u4EBA\u5723\u8BDE")],
    "7-22": [new TaoFestival("\u8D22\u5E1B\u661F\u541B\u6587\u8D22\u795E\u589E\u798F\u76F8\u516C\u674E\u8BE1\u7956\u5723\u8BDE")],
    "7-26": [new TaoFestival("\u5F20\u4E09\u4E30\u7956\u5E08\u5723\u8BDE")],
    "8-1": [new TaoFestival("\u8BB8\u771F\u541B\u98DE\u5347\u65E5")],
    "8-3": [new TaoFestival("\u4E5D\u5929\u53F8\u547D\u7076\u541B\u8BDE")],
    "8-5": [new TaoFestival("\u5317\u65B9\u96F7\u7956\u5723\u8BDE")],
    "8-10": [new TaoFestival("\u5317\u5CB3\u5927\u5E1D\u8BDE\u8FB0")],
    "8-15": [new TaoFestival("\u592A\u9634\u661F\u541B\u8BDE")],
    "9-1": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-2": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-3": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-4": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-5": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-6": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-7": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-8": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0")],
    "9-9": [new TaoFestival("\u5317\u6597\u4E5D\u7687\u964D\u4E16\u4E4B\u8FB0"), new TaoFestival("\u6597\u59E5\u5143\u541B\u5723\u8BDE"), new TaoFestival("\u91CD\u9633\u5E1D\u541B\u5723\u8BDE"), new TaoFestival("\u7384\u5929\u4E0A\u5E1D\u98DE\u5347"), new TaoFestival("\u9146\u90FD\u5927\u5E1D\u5723\u8BDE")],
    "9-22": [new TaoFestival("\u589E\u798F\u8D22\u795E\u8BDE")],
    "9-23": [new TaoFestival("\u8428\u7FC1\u771F\u541B\u5723\u8BDE")],
    "9-28": [new TaoFestival("\u4E94\u663E\u7075\u5B98\u9A6C\u5143\u5E05\u5723\u8BDE")],
    "10-1": [new TaoFestival("\u6C11\u5C81\u814A\u4E4B\u8FB0", "\u6C11\u5C81\u814A\uFF0C\u6B64\u65E5\u4E94\u5E1D\u4F1A\u4E8E\u5317\u65B9\u4E94\u7081\u9ED1\u5929"), new TaoFestival("\u4E1C\u7687\u5927\u5E1D\u5723\u8BDE")],
    "10-3": [new TaoFestival("\u4E09\u8305\u5E94\u5316\u771F\u541B\u5723\u8BDE")],
    "10-6": [new TaoFestival("\u5929\u66F9\u8BF8\u53F8\u4E94\u5CB3\u4E94\u5E1D\u5723\u8BDE")],
    "10-15": [new TaoFestival("\u4E0B\u5143\u6C34\u5B98\u5927\u5E1D\u5723\u8BDE"), new TaoFestival("\u5EFA\u751F\u5927\u4F1A", "\u6B64\u65E5\u4E0B\u5143\u89E3\u5384\uFF0C\u6C34\u5B98\u540C\u5929\u5730\u4E8C\u5B98\u8003\u6821\u7F6A\u798F")],
    "10-18": [new TaoFestival("\u5730\u6BCD\u5A18\u5A18\u5723\u8BDE")],
    "10-19": [new TaoFestival("\u957F\u6625\u90B1\u771F\u541B\u98DE\u5347")],
    "10-20": [new TaoFestival("\u865A\u9756\u5929\u5E08(\u5373\u4E09\u5341\u4EE3\u5929\u5E08\u5F18\u609F\u5F20\u771F\u4EBA)\u8BDE")],
    "11-6": [new TaoFestival("\u897F\u5CB3\u5927\u5E1D\u5723\u8BDE")],
    "11-9": [new TaoFestival("\u6E58\u5B50\u97E9\u7956\u5723\u8BDE")],
    "11-11": [new TaoFestival("\u592A\u4E59\u6551\u82E6\u5929\u5C0A\u5723\u8BDE")],
    "11-26": [new TaoFestival("\u5317\u65B9\u4E94\u9053\u5723\u8BDE")],
    "12-8": [new TaoFestival("\u738B\u4FAF\u814A\u4E4B\u8FB0", "\u738B\u4FAF\u814A\uFF0C\u6B64\u65E5\u4E94\u5E1D\u4F1A\u4E8E\u4E0A\u65B9\u7384\u90FD\u7389\u4EAC")],
    "12-16": [new TaoFestival("\u5357\u5CB3\u5927\u5E1D\u5723\u8BDE"), new TaoFestival("\u798F\u5FB7\u6B63\u795E\u8BDE")],
    "12-20": [new TaoFestival("\u9C81\u73ED\u5148\u5E08\u5723\u8BDE")],
    "12-21": [new TaoFestival("\u5929\u7337\u4E0A\u5E1D\u5723\u8BDE")],
    "12-22": [new TaoFestival("\u91CD\u9633\u7956\u5E08\u5723\u8BDE")],
    "12-23": [new TaoFestival("\u796D\u7076\u738B", "\u6700\u9002\u5B9C\u8C22\u65E7\u5E74\u592A\u5C81\uFF0C\u5F00\u542F\u62DC\u65B0\u5E74\u592A\u5C81")],
    "12-25": [new TaoFestival("\u7389\u5E1D\u5DE1\u5929"), new TaoFestival("\u5929\u795E\u4E0B\u964D")],
    "12-29": [new TaoFestival("\u6E05\u9759\u5B59\u771F\u541B(\u5B59\u4E0D\u4E8C)\u6210\u9053")]
  };
  var FotoFestival = class {
    constructor(name, result = "", everyMonth = false, remark = "") {
      this._name = name;
      this._result = result ? result : "";
      this._everyMonth = everyMonth;
      this._remark = remark;
    }
    getName() {
      return this._name;
    }
    getResult() {
      return this._result;
    }
    isEveryMonth() {
      return this._everyMonth;
    }
    getRemark() {
      return this._remark;
    }
    toString() {
      return this._name;
    }
    toFullString() {
      const l = [this._name];
      if (this._result) {
        l.push(this._result);
      }
      if (this._remark) {
        l.push(this._remark);
      }
      return l.join(" ");
    }
  };
  var _FotoUtil = class {
    static getXiu(month, day) {
      return _FotoUtil.XIU_27[(_FotoUtil.XIU_OFFSET[Math.abs(month) - 1] + day - 1) % _FotoUtil.XIU_27.length];
    }
  };
  var FotoUtil = _FotoUtil;
  FotoUtil.DAY_ZHAI_GUAN_YIN = ["1-8", "2-7", "2-9", "2-19", "3-3", "3-6", "3-13", "4-22", "5-3", "5-17", "6-16", "6-18", "6-19", "6-23", "7-13", "8-16", "9-19", "9-23", "10-2", "11-19", "11-24", "12-25"];
  FotoUtil.XIU_27 = [
    "{xx.jiao}",
    "{xx.kang}",
    "{xx.di}",
    "{xx.fang}",
    "{xx.xin}",
    "{xx.tail}",
    "{xx.ji}",
    "{xx.dou}",
    "{xx.nv}",
    "{xx.xu}",
    "{xx.wei}",
    "{xx.shi}",
    "{xx.qiang}",
    "{xx.kui}",
    "{xx.lou}",
    "{xx.vei}",
    "{xx.mao}",
    "{xx.bi}",
    "{xx.zi}",
    "{xx.can}",
    "{xx.jing}",
    "{xx.gui}",
    "{xx.liu}",
    "{xx.xing}",
    "{xx.zhang}",
    "{xx.yi}",
    "{xx.zhen}"
  ];
  FotoUtil.XIU_OFFSET = [11, 13, 15, 17, 19, 21, 24, 0, 2, 4, 7, 9];
  FotoUtil._DJ = "\u72AF\u8005\u593A\u7EAA";
  FotoUtil._JS = "\u72AF\u8005\u51CF\u5BFF";
  FotoUtil._SS = "\u72AF\u8005\u635F\u5BFF";
  FotoUtil._XL = "\u72AF\u8005\u524A\u7984\u593A\u7EAA";
  FotoUtil._JW = "\u72AF\u8005\u4E09\u5E74\u5185\u592B\u5987\u4FF1\u4EA1";
  FotoUtil._Y = new FotoFestival("\u6768\u516C\u5FCC");
  FotoUtil._T = new FotoFestival("\u56DB\u5929\u738B\u5DE1\u884C", "", true);
  FotoUtil._D = new FotoFestival("\u6597\u964D", _FotoUtil._DJ, true);
  FotoUtil._S = new FotoFestival("\u6708\u6714", _FotoUtil._DJ, true);
  FotoUtil._W = new FotoFestival("\u6708\u671B", _FotoUtil._DJ, true);
  FotoUtil._H = new FotoFestival("\u6708\u6666", _FotoUtil._JS, true);
  FotoUtil._L = new FotoFestival("\u96F7\u658B\u65E5", _FotoUtil._JS, true);
  FotoUtil._J = new FotoFestival("\u4E5D\u6BD2\u65E5", "\u72AF\u8005\u592D\u4EA1\uFF0C\u5947\u7978\u4E0D\u6D4B");
  FotoUtil._R = new FotoFestival("\u4EBA\u795E\u5728\u9634", "\u72AF\u8005\u5F97\u75C5", true, "\u5B9C\u5148\u4E00\u65E5\u5373\u6212");
  FotoUtil._M = new FotoFestival("\u53F8\u547D\u594F\u4E8B", _FotoUtil._JS, true, "\u5982\u6708\u5C0F\uFF0C\u5373\u6212\u5EFF\u4E5D");
  FotoUtil._HH = new FotoFestival("\u6708\u6666", _FotoUtil._JS, true, "\u5982\u6708\u5C0F\uFF0C\u5373\u6212\u5EFF\u4E5D");
  FotoUtil.FESTIVAL = {
    "1-1": [new FotoFestival("\u5929\u814A\uFF0C\u7389\u5E1D\u6821\u4E16\u4EBA\u795E\u6C14\u7984\u547D", _FotoUtil._XL), _FotoUtil._S],
    "1-3": [new FotoFestival("\u4E07\u795E\u90FD\u4F1A", _FotoUtil._DJ), _FotoUtil._D],
    "1-5": [new FotoFestival("\u4E94\u865A\u5FCC")],
    "1-6": [new FotoFestival("\u516D\u8017\u5FCC"), _FotoUtil._L],
    "1-7": [new FotoFestival("\u4E0A\u4F1A\u65E5", _FotoUtil._SS)],
    "1-8": [new FotoFestival("\u4E94\u6BBF\u960E\u7F57\u5929\u5B50\u8BDE", _FotoUtil._DJ), _FotoUtil._T],
    "1-9": [new FotoFestival("\u7389\u7687\u4E0A\u5E1D\u8BDE", _FotoUtil._DJ)],
    "1-13": [_FotoUtil._Y],
    "1-14": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS), _FotoUtil._T],
    "1-15": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS), new FotoFestival("\u4E0A\u5143\u795E\u4F1A", _FotoUtil._DJ), _FotoUtil._W, _FotoUtil._T],
    "1-16": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS)],
    "1-19": [new FotoFestival("\u957F\u6625\u771F\u4EBA\u8BDE")],
    "1-23": [new FotoFestival("\u4E09\u5C38\u795E\u594F\u4E8B"), _FotoUtil._T],
    "1-25": [_FotoUtil._H, new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", "\u72AF\u8005\u635F\u5BFF\uFF0C\u5B50\u5E26\u75BE")],
    "1-27": [_FotoUtil._D],
    "1-28": [_FotoUtil._R],
    "1-29": [_FotoUtil._T],
    "1-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "2-1": [new FotoFestival("\u4E00\u6BBF\u79E6\u5E7F\u738B\u8BDE", _FotoUtil._DJ), _FotoUtil._S],
    "2-2": [new FotoFestival("\u4E07\u795E\u90FD\u4F1A", _FotoUtil._DJ), new FotoFestival("\u798F\u5FB7\u571F\u5730\u6B63\u795E\u8BDE", "\u72AF\u8005\u5F97\u7978")],
    "2-3": [new FotoFestival("\u6587\u660C\u5E1D\u541B\u8BDE", _FotoUtil._XL), _FotoUtil._D],
    "2-6": [new FotoFestival("\u4E1C\u534E\u5E1D\u541B\u8BDE"), _FotoUtil._L],
    "2-8": [new FotoFestival("\u91CA\u8FE6\u725F\u5C3C\u4F5B\u51FA\u5BB6", _FotoUtil._DJ), new FotoFestival("\u4E09\u6BBF\u5B8B\u5E1D\u738B\u8BDE", _FotoUtil._DJ), new FotoFestival("\u5F20\u5927\u5E1D\u8BDE", _FotoUtil._DJ), _FotoUtil._T],
    "2-11": [_FotoUtil._Y],
    "2-14": [_FotoUtil._T],
    "2-15": [new FotoFestival("\u91CA\u8FE6\u725F\u5C3C\u4F5B\u6D85\u69C3", _FotoUtil._XL), new FotoFestival("\u592A\u4E0A\u8001\u541B\u8BDE", _FotoUtil._XL), new FotoFestival("\u6708\u671B", _FotoUtil._XL, true), _FotoUtil._T],
    "2-17": [new FotoFestival("\u4E1C\u65B9\u675C\u5C06\u519B\u8BDE")],
    "2-18": [new FotoFestival("\u56DB\u6BBF\u4E94\u5B98\u738B\u8BDE", _FotoUtil._XL), new FotoFestival("\u81F3\u5723\u5148\u5E08\u5B54\u5B50\u8BB3\u8FB0", _FotoUtil._XL)],
    "2-19": [new FotoFestival("\u89C2\u97F3\u5927\u58EB\u8BDE", _FotoUtil._DJ)],
    "2-21": [new FotoFestival("\u666E\u8D24\u83E9\u8428\u8BDE")],
    "2-23": [_FotoUtil._T],
    "2-25": [_FotoUtil._H],
    "2-27": [_FotoUtil._D],
    "2-28": [_FotoUtil._R],
    "2-29": [_FotoUtil._T],
    "2-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "3-1": [new FotoFestival("\u4E8C\u6BBF\u695A\u6C5F\u738B\u8BDE", _FotoUtil._DJ), _FotoUtil._S],
    "3-3": [new FotoFestival("\u7384\u5929\u4E0A\u5E1D\u8BDE", _FotoUtil._DJ), _FotoUtil._D],
    "3-6": [_FotoUtil._L],
    "3-8": [new FotoFestival("\u516D\u6BBF\u535E\u57CE\u738B\u8BDE", _FotoUtil._DJ), _FotoUtil._T],
    "3-9": [new FotoFestival("\u725B\u9B3C\u795E\u51FA", "\u72AF\u8005\u4EA7\u6076\u80CE"), _FotoUtil._Y],
    "3-12": [new FotoFestival("\u4E2D\u592E\u4E94\u9053\u8BDE")],
    "3-14": [_FotoUtil._T],
    "3-15": [new FotoFestival("\u660A\u5929\u4E0A\u5E1D\u8BDE", _FotoUtil._DJ), new FotoFestival("\u7384\u575B\u8BDE", _FotoUtil._DJ), _FotoUtil._W, _FotoUtil._T],
    "3-16": [new FotoFestival("\u51C6\u63D0\u83E9\u8428\u8BDE", _FotoUtil._DJ)],
    "3-19": [new FotoFestival("\u4E2D\u5CB3\u5927\u5E1D\u8BDE"), new FotoFestival("\u540E\u571F\u5A18\u5A18\u8BDE"), new FotoFestival("\u4E09\u8305\u964D")],
    "3-20": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._SS), new FotoFestival("\u5B50\u5B59\u5A18\u5A18\u8BDE")],
    "3-23": [_FotoUtil._T],
    "3-25": [_FotoUtil._H],
    "3-27": [new FotoFestival("\u4E03\u6BBF\u6CF0\u5C71\u738B\u8BDE"), _FotoUtil._D],
    "3-28": [_FotoUtil._R, new FotoFestival("\u82CD\u9889\u81F3\u5723\u5148\u5E08\u8BDE", _FotoUtil._XL), new FotoFestival("\u4E1C\u5CB3\u5927\u5E1D\u8BDE")],
    "3-29": [_FotoUtil._T],
    "3-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "4-1": [new FotoFestival("\u516B\u6BBF\u90FD\u5E02\u738B\u8BDE", _FotoUtil._DJ), _FotoUtil._S],
    "4-3": [_FotoUtil._D],
    "4-4": [new FotoFestival("\u4E07\u795E\u5584\u4F1A", "\u72AF\u8005\u5931\u763C\u592D\u80CE"), new FotoFestival("\u6587\u6B8A\u83E9\u8428\u8BDE")],
    "4-6": [_FotoUtil._L],
    "4-7": [new FotoFestival("\u5357\u6597\u3001\u5317\u6597\u3001\u897F\u6597\u540C\u964D", _FotoUtil._JS), _FotoUtil._Y],
    "4-8": [new FotoFestival("\u91CA\u8FE6\u725F\u5C3C\u4F5B\u8BDE", _FotoUtil._DJ), new FotoFestival("\u4E07\u795E\u5584\u4F1A", "\u72AF\u8005\u5931\u763C\u592D\u80CE"), new FotoFestival("\u5584\u6076\u7AE5\u5B50\u964D", "\u72AF\u8005\u8840\u6B7B"), new FotoFestival("\u4E5D\u6BBF\u5E73\u7B49\u738B\u8BDE"), _FotoUtil._T],
    "4-14": [new FotoFestival("\u7EAF\u9633\u7956\u5E08\u8BDE", _FotoUtil._JS), _FotoUtil._T],
    "4-15": [_FotoUtil._W, new FotoFestival("\u949F\u79BB\u7956\u5E08\u8BDE"), _FotoUtil._T],
    "4-16": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._SS)],
    "4-17": [new FotoFestival("\u5341\u6BBF\u8F6C\u8F6E\u738B\u8BDE", _FotoUtil._DJ)],
    "4-18": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._SS), new FotoFestival("\u7D2B\u5FBD\u5927\u5E1D\u8BDE", _FotoUtil._SS)],
    "4-20": [new FotoFestival("\u773C\u5149\u5723\u6BCD\u8BDE")],
    "4-23": [_FotoUtil._T],
    "4-25": [_FotoUtil._H],
    "4-27": [_FotoUtil._D],
    "4-28": [_FotoUtil._R],
    "4-29": [_FotoUtil._T],
    "4-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "5-1": [new FotoFestival("\u5357\u6781\u957F\u751F\u5927\u5E1D\u8BDE", _FotoUtil._DJ), _FotoUtil._S],
    "5-3": [_FotoUtil._D],
    "5-5": [new FotoFestival("\u5730\u814A", _FotoUtil._XL), new FotoFestival("\u4E94\u5E1D\u6821\u5B9A\u751F\u4EBA\u5B98\u7235", _FotoUtil._XL), _FotoUtil._J, _FotoUtil._Y],
    "5-6": [_FotoUtil._J, _FotoUtil._L],
    "5-7": [_FotoUtil._J],
    "5-8": [new FotoFestival("\u5357\u65B9\u4E94\u9053\u8BDE"), _FotoUtil._T],
    "5-11": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._SS), new FotoFestival("\u5929\u4E0B\u90FD\u57CE\u968D\u8BDE")],
    "5-12": [new FotoFestival("\u70B3\u7075\u516C\u8BDE")],
    "5-13": [new FotoFestival("\u5173\u5723\u964D", _FotoUtil._XL)],
    "5-14": [new FotoFestival("\u591C\u5B50\u65F6\u4E3A\u5929\u5730\u4EA4\u6CF0", _FotoUtil._JW), _FotoUtil._T],
    "5-15": [_FotoUtil._W, _FotoUtil._J, _FotoUtil._T],
    "5-16": [new FotoFestival("\u4E5D\u6BD2\u65E5", _FotoUtil._JW), new FotoFestival("\u5929\u5730\u5143\u6C14\u9020\u5316\u4E07\u7269\u4E4B\u8FB0", _FotoUtil._JW)],
    "5-17": [_FotoUtil._J],
    "5-18": [new FotoFestival("\u5F20\u5929\u5E08\u8BDE")],
    "5-22": [new FotoFestival("\u5B5D\u5A25\u795E\u8BDE", _FotoUtil._DJ)],
    "5-23": [_FotoUtil._T],
    "5-25": [_FotoUtil._J, _FotoUtil._H],
    "5-26": [_FotoUtil._J],
    "5-27": [_FotoUtil._J, _FotoUtil._D],
    "5-28": [_FotoUtil._R],
    "5-29": [_FotoUtil._T],
    "5-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "6-1": [_FotoUtil._S],
    "6-3": [new FotoFestival("\u97E6\u9A6E\u83E9\u8428\u5723\u8BDE"), _FotoUtil._D, _FotoUtil._Y],
    "6-5": [new FotoFestival("\u5357\u8D61\u90E8\u6D32\u8F6C\u5927\u8F6E", _FotoUtil._SS)],
    "6-6": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._SS), _FotoUtil._L],
    "6-8": [_FotoUtil._T],
    "6-10": [new FotoFestival("\u91D1\u7C9F\u5982\u6765\u8BDE")],
    "6-14": [_FotoUtil._T],
    "6-15": [_FotoUtil._W, _FotoUtil._T],
    "6-19": [new FotoFestival("\u89C2\u4E16\u97F3\u83E9\u8428\u6210\u9053", _FotoUtil._DJ)],
    "6-23": [new FotoFestival("\u5357\u65B9\u706B\u795E\u8BDE", "\u72AF\u8005\u906D\u56DE\u7984"), _FotoUtil._T],
    "6-24": [new FotoFestival("\u96F7\u7956\u8BDE", _FotoUtil._XL), new FotoFestival("\u5173\u5E1D\u8BDE", _FotoUtil._XL)],
    "6-25": [_FotoUtil._H],
    "6-27": [_FotoUtil._D],
    "6-28": [_FotoUtil._R],
    "6-29": [_FotoUtil._T],
    "6-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "7-1": [_FotoUtil._S, _FotoUtil._Y],
    "7-3": [_FotoUtil._D],
    "7-5": [new FotoFestival("\u4E2D\u4F1A\u65E5", _FotoUtil._SS, false, "\u4E00\u4F5C\u521D\u4E03")],
    "7-6": [_FotoUtil._L],
    "7-7": [new FotoFestival("\u9053\u5FB7\u814A", _FotoUtil._XL), new FotoFestival("\u4E94\u5E1D\u6821\u751F\u4EBA\u5584\u6076", _FotoUtil._XL), new FotoFestival("\u9B41\u661F\u8BDE", _FotoUtil._XL)],
    "7-8": [_FotoUtil._T],
    "7-10": [new FotoFestival("\u9634\u6BD2\u65E5", "", false, "\u5927\u5FCC")],
    "7-12": [new FotoFestival("\u957F\u771F\u8C2D\u771F\u4EBA\u8BDE")],
    "7-13": [new FotoFestival("\u5927\u52BF\u81F3\u83E9\u8428\u8BDE", _FotoUtil._JS)],
    "7-14": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS), _FotoUtil._T],
    "7-15": [_FotoUtil._W, new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._DJ), new FotoFestival("\u5730\u5B98\u6821\u7C4D", _FotoUtil._DJ), _FotoUtil._T],
    "7-16": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS)],
    "7-18": [new FotoFestival("\u897F\u738B\u6BCD\u8BDE", _FotoUtil._DJ)],
    "7-19": [new FotoFestival("\u592A\u5C81\u8BDE", _FotoUtil._DJ)],
    "7-22": [new FotoFestival("\u589E\u798F\u8D22\u795E\u8BDE", _FotoUtil._XL)],
    "7-23": [_FotoUtil._T],
    "7-25": [_FotoUtil._H],
    "7-27": [_FotoUtil._D],
    "7-28": [_FotoUtil._R],
    "7-29": [_FotoUtil._Y, _FotoUtil._T],
    "7-30": [new FotoFestival("\u5730\u85CF\u83E9\u8428\u8BDE", _FotoUtil._DJ), _FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "8-1": [_FotoUtil._S, new FotoFestival("\u8BB8\u771F\u541B\u8BDE")],
    "8-3": [_FotoUtil._D, new FotoFestival("\u5317\u6597\u8BDE", _FotoUtil._XL), new FotoFestival("\u53F8\u547D\u7076\u541B\u8BDE", "\u72AF\u8005\u906D\u56DE\u7984")],
    "8-5": [new FotoFestival("\u96F7\u58F0\u5927\u5E1D\u8BDE", _FotoUtil._DJ)],
    "8-6": [_FotoUtil._L],
    "8-8": [_FotoUtil._T],
    "8-10": [new FotoFestival("\u5317\u6597\u5927\u5E1D\u8BDE")],
    "8-12": [new FotoFestival("\u897F\u65B9\u4E94\u9053\u8BDE")],
    "8-14": [_FotoUtil._T],
    "8-15": [_FotoUtil._W, new FotoFestival("\u592A\u660E\u671D\u5143", "\u72AF\u8005\u66B4\u4EA1", false, "\u5B9C\u711A\u9999\u5B88\u591C"), _FotoUtil._T],
    "8-16": [new FotoFestival("\u5929\u66F9\u63A0\u5237\u771F\u541B\u964D", "\u72AF\u8005\u8D2B\u592D")],
    "8-18": [new FotoFestival("\u5929\u4EBA\u5174\u798F\u4E4B\u8FB0", "", false, "\u5B9C\u658B\u6212\uFF0C\u5B58\u60F3\u5409\u4E8B")],
    "8-23": [new FotoFestival("\u6C49\u6052\u5019\u5F20\u663E\u738B\u8BDE"), _FotoUtil._T],
    "8-24": [new FotoFestival("\u7076\u541B\u592B\u4EBA\u8BDE")],
    "8-25": [_FotoUtil._H],
    "8-27": [_FotoUtil._D, new FotoFestival("\u81F3\u5723\u5148\u5E08\u5B54\u5B50\u8BDE", _FotoUtil._XL), _FotoUtil._Y],
    "8-28": [_FotoUtil._R, new FotoFestival("\u56DB\u5929\u4F1A\u4E8B")],
    "8-29": [_FotoUtil._T],
    "8-30": [new FotoFestival("\u8BF8\u795E\u8003\u6821", "\u72AF\u8005\u593A\u7B97"), _FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "9-1": [_FotoUtil._S, new FotoFestival("\u5357\u6597\u8BDE", _FotoUtil._XL), new FotoFestival("\u5317\u6597\u4E5D\u661F\u964D\u4E16", _FotoUtil._DJ, false, "\u6B64\u4E5D\u65E5\u4FF1\u5B9C\u658B\u6212")],
    "9-3": [_FotoUtil._D, new FotoFestival("\u4E94\u761F\u795E\u8BDE")],
    "9-6": [_FotoUtil._L],
    "9-8": [_FotoUtil._T],
    "9-9": [new FotoFestival("\u6597\u6BCD\u8BDE", _FotoUtil._XL), new FotoFestival("\u9146\u90FD\u5927\u5E1D\u8BDE"), new FotoFestival("\u7384\u5929\u4E0A\u5E1D\u98DE\u5347")],
    "9-10": [new FotoFestival("\u6597\u6BCD\u964D", _FotoUtil._DJ)],
    "9-11": [new FotoFestival("\u5B9C\u6212")],
    "9-13": [new FotoFestival("\u5B5F\u5A46\u5C0A\u795E\u8BDE")],
    "9-14": [_FotoUtil._T],
    "9-15": [_FotoUtil._W, _FotoUtil._T],
    "9-17": [new FotoFestival("\u91D1\u9F99\u56DB\u5927\u738B\u8BDE", "\u72AF\u8005\u906D\u6C34\u5384")],
    "9-19": [new FotoFestival("\u65E5\u5BAB\u6708\u5BAB\u4F1A\u5408", _FotoUtil._JS), new FotoFestival("\u89C2\u4E16\u97F3\u83E9\u8428\u8BDE", _FotoUtil._JS)],
    "9-23": [_FotoUtil._T],
    "9-25": [_FotoUtil._H, _FotoUtil._Y],
    "9-27": [_FotoUtil._D],
    "9-28": [_FotoUtil._R],
    "9-29": [_FotoUtil._T],
    "9-30": [new FotoFestival("\u836F\u5E08\u7409\u7483\u5149\u4F5B\u8BDE", "\u72AF\u8005\u5371\u75BE"), _FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "10-1": [_FotoUtil._S, new FotoFestival("\u6C11\u5C81\u814A", _FotoUtil._DJ), new FotoFestival("\u56DB\u5929\u738B\u964D", "\u72AF\u8005\u4E00\u5E74\u5185\u6B7B")],
    "10-3": [_FotoUtil._D, new FotoFestival("\u4E09\u8305\u8BDE")],
    "10-5": [new FotoFestival("\u4E0B\u4F1A\u65E5", _FotoUtil._JS), new FotoFestival("\u8FBE\u6469\u7956\u5E08\u8BDE", _FotoUtil._JS)],
    "10-6": [_FotoUtil._L, new FotoFestival("\u5929\u66F9\u8003\u5BDF", _FotoUtil._DJ)],
    "10-8": [new FotoFestival("\u4F5B\u6D85\u69C3\u65E5", "", false, "\u5927\u5FCC\u8272\u6B32"), _FotoUtil._T],
    "10-10": [new FotoFestival("\u56DB\u5929\u738B\u964D", "\u72AF\u8005\u4E00\u5E74\u5185\u6B7B")],
    "10-11": [new FotoFestival("\u5B9C\u6212")],
    "10-14": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS), _FotoUtil._T],
    "10-15": [_FotoUtil._W, new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._DJ), new FotoFestival("\u4E0B\u5143\u6C34\u5E9C\u6821\u7C4D", _FotoUtil._DJ), _FotoUtil._T],
    "10-16": [new FotoFestival("\u4E09\u5143\u964D", _FotoUtil._JS), _FotoUtil._T],
    "10-23": [_FotoUtil._Y, _FotoUtil._T],
    "10-25": [_FotoUtil._H],
    "10-27": [_FotoUtil._D, new FotoFestival("\u5317\u6781\u7D2B\u5FBD\u5927\u5E1D\u964D")],
    "10-28": [_FotoUtil._R],
    "10-29": [_FotoUtil._T],
    "10-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "11-1": [_FotoUtil._S],
    "11-3": [_FotoUtil._D],
    "11-4": [new FotoFestival("\u81F3\u5723\u5148\u5E08\u5B54\u5B50\u8BDE", _FotoUtil._XL)],
    "11-6": [new FotoFestival("\u897F\u5CB3\u5927\u5E1D\u8BDE")],
    "11-8": [_FotoUtil._T],
    "11-11": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._DJ), new FotoFestival("\u592A\u4E59\u6551\u82E6\u5929\u5C0A\u8BDE", _FotoUtil._DJ)],
    "11-14": [_FotoUtil._T],
    "11-15": [new FotoFestival("\u6708\u671B", "\u4E0A\u534A\u591C\u72AF\u7537\u6B7B \u4E0B\u534A\u591C\u72AF\u5973\u6B7B"), new FotoFestival("\u56DB\u5929\u738B\u5DE1\u884C", "\u4E0A\u534A\u591C\u72AF\u7537\u6B7B \u4E0B\u534A\u591C\u72AF\u5973\u6B7B")],
    "11-17": [new FotoFestival("\u963F\u5F25\u9640\u4F5B\u8BDE")],
    "11-19": [new FotoFestival("\u592A\u9633\u65E5\u5BAB\u8BDE", "\u72AF\u8005\u5F97\u5947\u7978")],
    "11-21": [_FotoUtil._Y],
    "11-23": [new FotoFestival("\u5F20\u4ED9\u8BDE", "\u72AF\u8005\u7EDD\u55E3"), _FotoUtil._T],
    "11-25": [new FotoFestival("\u63A0\u5237\u5927\u592B\u964D", "\u72AF\u8005\u906D\u5927\u51F6"), _FotoUtil._H],
    "11-26": [new FotoFestival("\u5317\u65B9\u4E94\u9053\u8BDE")],
    "11-27": [_FotoUtil._D],
    "11-28": [_FotoUtil._R],
    "11-29": [_FotoUtil._T],
    "11-30": [_FotoUtil._HH, _FotoUtil._M, _FotoUtil._T],
    "12-1": [_FotoUtil._S],
    "12-3": [_FotoUtil._D],
    "12-6": [new FotoFestival("\u5929\u5730\u4ED3\u5F00\u65E5", _FotoUtil._JS), _FotoUtil._L],
    "12-7": [new FotoFestival("\u63A0\u5237\u5927\u592B\u964D", "\u72AF\u8005\u5F97\u6076\u75BE")],
    "12-8": [new FotoFestival("\u738B\u4FAF\u814A", _FotoUtil._DJ), new FotoFestival("\u91CA\u8FE6\u5982\u6765\u6210\u4F5B\u4E4B\u8FB0"), _FotoUtil._T, new FotoFestival("\u521D\u65EC\u5185\u620A\u65E5\uFF0C\u4EA6\u540D\u738B\u4FAF\u814A", _FotoUtil._DJ)],
    "12-12": [new FotoFestival("\u592A\u7D20\u4E09\u5143\u541B\u671D\u771F")],
    "12-14": [_FotoUtil._T],
    "12-15": [_FotoUtil._W, _FotoUtil._T],
    "12-16": [new FotoFestival("\u5357\u5CB3\u5927\u5E1D\u8BDE")],
    "12-19": [_FotoUtil._Y],
    "12-20": [new FotoFestival("\u5929\u5730\u4EA4\u9053", "\u72AF\u8005\u4FC3\u5BFF")],
    "12-21": [new FotoFestival("\u5929\u7337\u4E0A\u5E1D\u8BDE")],
    "12-23": [new FotoFestival("\u4E94\u5CB3\u8BDE\u964D"), _FotoUtil._T],
    "12-24": [new FotoFestival("\u53F8\u4ECA\u671D\u5929\u594F\u4EBA\u5584\u6076", "\u72AF\u8005\u5F97\u5927\u7978")],
    "12-25": [new FotoFestival("\u4E09\u6E05\u7389\u5E1D\u540C\u964D\uFF0C\u8003\u5BDF\u5584\u6076", "\u72AF\u8005\u5F97\u5947\u7978"), _FotoUtil._H],
    "12-27": [_FotoUtil._D],
    "12-28": [_FotoUtil._R],
    "12-29": [new FotoFestival("\u534E\u4E25\u83E9\u8428\u8BDE"), _FotoUtil._T],
    "12-30": [new FotoFestival("\u8BF8\u795E\u4E0B\u964D\uFF0C\u5BDF\u8BBF\u5584\u6076", "\u72AF\u8005\u7537\u5973\u4FF1\u4EA1")]
  };
  FotoUtil.OTHER_FESTIVAL = {
    "1-1": ["\u5F25\u52D2\u83E9\u8428\u5723\u8BDE"],
    "1-6": ["\u5B9A\u5149\u4F5B\u5723\u8BDE"],
    "2-8": ["\u91CA\u8FE6\u725F\u5C3C\u4F5B\u51FA\u5BB6"],
    "2-15": ["\u91CA\u8FE6\u725F\u5C3C\u4F5B\u6D85\u69C3"],
    "2-19": ["\u89C2\u4E16\u97F3\u83E9\u8428\u5723\u8BDE"],
    "2-21": ["\u666E\u8D24\u83E9\u8428\u5723\u8BDE"],
    "3-16": ["\u51C6\u63D0\u83E9\u8428\u5723\u8BDE"],
    "4-4": ["\u6587\u6B8A\u83E9\u8428\u5723\u8BDE"],
    "4-8": ["\u91CA\u8FE6\u725F\u5C3C\u4F5B\u5723\u8BDE"],
    "4-15": ["\u4F5B\u5409\u7965\u65E5"],
    "4-28": ["\u836F\u738B\u83E9\u8428\u5723\u8BDE"],
    "5-13": ["\u4F3D\u84DD\u83E9\u8428\u5723\u8BDE"],
    "6-3": ["\u97E6\u9A6E\u83E9\u8428\u5723\u8BDE"],
    "6-19": ["\u89C2\u97F3\u83E9\u8428\u6210\u9053"],
    "7-13": ["\u5927\u52BF\u81F3\u83E9\u8428\u5723\u8BDE"],
    "7-15": ["\u4F5B\u6B22\u559C\u65E5"],
    "7-24": ["\u9F99\u6811\u83E9\u8428\u5723\u8BDE"],
    "7-30": ["\u5730\u85CF\u83E9\u8428\u5723\u8BDE"],
    "8-15": ["\u6708\u5149\u83E9\u8428\u5723\u8BDE"],
    "8-22": ["\u71C3\u706F\u4F5B\u5723\u8BDE"],
    "9-9": ["\u6469\u5229\u652F\u5929\u83E9\u8428\u5723\u8BDE"],
    "9-19": ["\u89C2\u4E16\u97F3\u83E9\u8428\u51FA\u5BB6"],
    "9-30": ["\u836F\u5E08\u7409\u7483\u5149\u4F5B\u5723\u8BDE"],
    "10-5": ["\u8FBE\u6469\u7956\u5E08\u5723\u8BDE"],
    "10-20": ["\u6587\u6B8A\u83E9\u8428\u51FA\u5BB6"],
    "11-17": ["\u963F\u5F25\u9640\u4F5B\u5723\u8BDE"],
    "11-19": ["\u65E5\u5149\u83E9\u8428\u5723\u8BDE"],
    "12-8": ["\u91CA\u8FE6\u725F\u5C3C\u4F5B\u6210\u9053"],
    "12-23": ["\u76D1\u658B\u83E9\u8428\u5723\u8BDE"],
    "12-29": ["\u534E\u4E25\u83E9\u8428\u5723\u8BDE"]
  };
  var NineStarUtil = class {
  };
  NineStarUtil.NUMBER = [
    "{n.one}",
    "{n.two}",
    "{n.three}",
    "{n.four}",
    "{n.five}",
    "{n.six}",
    "{n.seven}",
    "{n.eight}",
    "{n.nine}"
  ];
  NineStarUtil.WU_XING = [
    "{wx.shui}",
    "{wx.tu}",
    "{wx.mu}",
    "{wx.mu}",
    "{wx.tu}",
    "{wx.jin}",
    "{wx.jin}",
    "{wx.tu}",
    "{wx.huo}"
  ];
  NineStarUtil.POSITION = [
    "{bg.kan}",
    "{bg.kun}",
    "{bg.zhen}",
    "{bg.xun}",
    "{ps.center}",
    "{bg.qian}",
    "{bg.dui}",
    "{bg.gen}",
    "{bg.li}"
  ];
  NineStarUtil.LUCK_XUAN_KONG = [
    "{s.goodLuck}",
    "{s.badLuck}",
    "{s.badLuck}",
    "{s.goodLuck}",
    "{s.badLuck}",
    "{s.goodLuck}",
    "{s.badLuck}",
    "{s.goodLuck}",
    "{s.goodLuck}"
  ];
  NineStarUtil.YIN_YANG_QI_MEN = [
    "{s.yang}",
    "{s.yin}",
    "{s.yang}",
    "{s.yang}",
    "{s.yang}",
    "{s.yin}",
    "{s.yin}",
    "{s.yang}",
    "{s.yin}"
  ];
  NineStarUtil.COLOR = [
    "{s.white}",
    "{s.black}",
    "{s.blue}",
    "{s.green}",
    "{s.yellow}",
    "{s.white}",
    "{s.red}",
    "{s.white}",
    "{s.purple}"
  ];
  var _I18n = class {
    static updateArray(c) {
      const v = _I18n._ARRAYS[c];
      const o = _I18n._OBJ_ARRAYS[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const arr = v[k];
        for (let i = 0, j = arr.length; i < j; i++) {
          o[k][i] = arr[i].replace(/{(.[^}]*)}/g, (_$0, $1) => {
            return _I18n.getMessage($1);
          });
        }
      }
    }
    static updateStringDictionary(c) {
      const v = _I18n._DICT_STRING[c];
      const o = _I18n._OBJ_STRING[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const dict = v[k];
        const subKeys = Object.keys(dict);
        for (let m = 0, n = subKeys.length; m < n; m++) {
          const key = subKeys[m];
          const i = key.replace(/{(.[^}]*)}/g, (_$0, $1) => {
            return _I18n.getMessage($1);
          });
          o[k][i] = dict[key].replace(/{(.[^}]*)}/g, (_$0, $1) => {
            return _I18n.getMessage($1);
          });
        }
      }
    }
    static updateNumberDictionary(c) {
      const v = _I18n._DICT_NUMBER[c];
      const o = _I18n._OBJ_NUMBER[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const dict = v[k];
        const subKeys = Object.keys(dict);
        for (let m = 0, n = subKeys.length; m < n; m++) {
          const key = subKeys[m];
          const i = key.replace(/{(.[^}]*)}/g, (_$0, $1) => {
            return _I18n.getMessage($1);
          });
          o[k][i] = dict[key];
        }
      }
    }
    static updateArrayDictionary(c) {
      const v = _I18n._DICT_ARRAY[c];
      const o = _I18n._OBJ_ARRAY[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const dict = v[k];
        const subKeys = Object.keys(dict);
        for (let m = 0, n = subKeys.length; m < n; m++) {
          const key = subKeys[m];
          const x2 = key.replace(/{(.[^}]*)}/g, (_$0, $1) => {
            return _I18n.getMessage($1);
          });
          const arr = dict[key];
          for (let i = 0, j = arr.length; i < j; i++) {
            arr[i] = arr[i].replace(/{(.[^}]*)}/g, (_$0, $1) => {
              return _I18n.getMessage($1);
            });
          }
          o[k][x2] = arr;
        }
      }
    }
    static update() {
      let keys = Object.keys(_I18n._ARRAYS);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.updateArray(keys[x]);
      }
      keys = Object.keys(_I18n._DICT_STRING);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.updateStringDictionary(keys[x]);
      }
      keys = Object.keys(_I18n._DICT_NUMBER);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.updateNumberDictionary(keys[x]);
      }
      keys = Object.keys(_I18n._DICT_ARRAY);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.updateArrayDictionary(keys[x]);
      }
    }
    static setMessages(lang, messages) {
      if (!messages) {
        return;
      }
      if (!_I18n._MESSAGES[lang]) {
        _I18n._MESSAGES[lang] = {};
      }
      const keys = Object.keys(messages);
      for (let x = 0, y = keys.length; x < y; x++) {
        const key = keys[x];
        _I18n._MESSAGES[lang][key] = messages[key];
      }
      _I18n.update();
    }
    static getMessage(key) {
      let s = _I18n._MESSAGES[_I18n._LANG][key];
      if (void 0 == s) {
        s = _I18n._MESSAGES[_I18n._DEFAULT_LANG][key];
      }
      if (void 0 == s) {
        s = key;
      }
      return s;
    }
    static setLanguage(lang) {
      if (_I18n._MESSAGES[lang]) {
        _I18n._LANG = lang;
        _I18n.update();
      }
    }
    static getLanguage() {
      return _I18n._LANG;
    }
    static initArray(c) {
      const v = _I18n._ARRAYS[c];
      const o = _I18n._OBJ_ARRAYS[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        v[k].length = 0;
        const arr = o[k];
        for (let i = 0, j = arr.length; i < j; i++) {
          v[k].push(arr[i]);
        }
      }
    }
    static initArrayDictionary(c) {
      const v = _I18n._DICT_ARRAY[c];
      const o = _I18n._OBJ_ARRAY[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const dict = o[k];
        const subKeys = Object.keys(dict);
        for (let m = 0, n = subKeys.length; m < n; m++) {
          const key = subKeys[m];
          v[k][key] = dict[key];
        }
      }
    }
    static initStringDictionary(c) {
      const v = _I18n._DICT_STRING[c];
      const o = _I18n._OBJ_STRING[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const dict = o[k];
        const subKeys = Object.keys(dict);
        for (let m = 0, n = subKeys.length; m < n; m++) {
          const key = subKeys[m];
          v[k][key] = dict[key];
        }
      }
    }
    static initNumberDictionary(c) {
      const v = _I18n._DICT_NUMBER[c];
      const o = _I18n._OBJ_NUMBER[c];
      const keys = Object.keys(v);
      for (let x = 0, y = keys.length; x < y; x++) {
        const k = keys[x];
        const dict = o[k];
        const subKeys = Object.keys(dict);
        for (let m = 0, n = subKeys.length; m < n; m++) {
          const key = subKeys[m];
          v[k][key] = dict[key];
        }
      }
    }
    static init() {
      if (_I18n._INIT) {
        return;
      }
      _I18n._INIT = true;
      let keys = Object.keys(_I18n._ARRAYS);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.initArray(keys[x]);
      }
      keys = Object.keys(_I18n._DICT_STRING);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.initStringDictionary(keys[x]);
      }
      keys = Object.keys(_I18n._DICT_NUMBER);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.initNumberDictionary(keys[x]);
      }
      keys = Object.keys(_I18n._DICT_ARRAY);
      for (let x = 0, y = keys.length; x < y; x++) {
        _I18n.initArrayDictionary(keys[x]);
      }
      _I18n.setLanguage(_I18n._DEFAULT_LANG);
    }
  };
  var I18n = _I18n;
  I18n._DEFAULT_LANG = "chs";
  I18n._INIT = false;
  I18n._MESSAGES = {
    "chs": {
      "tg.jia": "\u7532",
      "tg.yi": "\u4E59",
      "tg.bing": "\u4E19",
      "tg.ding": "\u4E01",
      "tg.wu": "\u620A",
      "tg.ji": "\u5DF1",
      "tg.geng": "\u5E9A",
      "tg.xin": "\u8F9B",
      "tg.ren": "\u58EC",
      "tg.gui": "\u7678",
      "dz.zi": "\u5B50",
      "dz.chou": "\u4E11",
      "dz.yin": "\u5BC5",
      "dz.mao": "\u536F",
      "dz.chen": "\u8FB0",
      "dz.si": "\u5DF3",
      "dz.wu": "\u5348",
      "dz.wei": "\u672A",
      "dz.shen": "\u7533",
      "dz.you": "\u9149",
      "dz.xu": "\u620C",
      "dz.hai": "\u4EA5",
      "zx.jian": "\u5EFA",
      "zx.chu": "\u9664",
      "zx.man": "\u6EE1",
      "zx.ping": "\u5E73",
      "zx.ding": "\u5B9A",
      "zx.zhi": "\u6267",
      "zx.po": "\u7834",
      "zx.wei": "\u5371",
      "zx.cheng": "\u6210",
      "zx.shou": "\u6536",
      "zx.kai": "\u5F00",
      "zx.bi": "\u95ED",
      "jz.jiaZi": "\u7532\u5B50",
      "jz.yiChou": "\u4E59\u4E11",
      "jz.bingYin": "\u4E19\u5BC5",
      "jz.dingMao": "\u4E01\u536F",
      "jz.wuChen": "\u620A\u8FB0",
      "jz.jiSi": "\u5DF1\u5DF3",
      "jz.gengWu": "\u5E9A\u5348",
      "jz.xinWei": "\u8F9B\u672A",
      "jz.renShen": "\u58EC\u7533",
      "jz.guiYou": "\u7678\u9149",
      "jz.jiaXu": "\u7532\u620C",
      "jz.yiHai": "\u4E59\u4EA5",
      "jz.bingZi": "\u4E19\u5B50",
      "jz.dingChou": "\u4E01\u4E11",
      "jz.wuYin": "\u620A\u5BC5",
      "jz.jiMao": "\u5DF1\u536F",
      "jz.gengChen": "\u5E9A\u8FB0",
      "jz.xinSi": "\u8F9B\u5DF3",
      "jz.renWu": "\u58EC\u5348",
      "jz.guiWei": "\u7678\u672A",
      "jz.jiaShen": "\u7532\u7533",
      "jz.yiYou": "\u4E59\u9149",
      "jz.bingXu": "\u4E19\u620C",
      "jz.dingHai": "\u4E01\u4EA5",
      "jz.wuZi": "\u620A\u5B50",
      "jz.jiChou": "\u5DF1\u4E11",
      "jz.gengYin": "\u5E9A\u5BC5",
      "jz.xinMao": "\u8F9B\u536F",
      "jz.renChen": "\u58EC\u8FB0",
      "jz.guiSi": "\u7678\u5DF3",
      "jz.jiaWu": "\u7532\u5348",
      "jz.yiWei": "\u4E59\u672A",
      "jz.bingShen": "\u4E19\u7533",
      "jz.dingYou": "\u4E01\u9149",
      "jz.wuXu": "\u620A\u620C",
      "jz.jiHai": "\u5DF1\u4EA5",
      "jz.gengZi": "\u5E9A\u5B50",
      "jz.xinChou": "\u8F9B\u4E11",
      "jz.renYin": "\u58EC\u5BC5",
      "jz.guiMao": "\u7678\u536F",
      "jz.jiaChen": "\u7532\u8FB0",
      "jz.yiSi": "\u4E59\u5DF3",
      "jz.bingWu": "\u4E19\u5348",
      "jz.dingWei": "\u4E01\u672A",
      "jz.wuShen": "\u620A\u7533",
      "jz.jiYou": "\u5DF1\u9149",
      "jz.gengXu": "\u5E9A\u620C",
      "jz.xinHai": "\u8F9B\u4EA5",
      "jz.renZi": "\u58EC\u5B50",
      "jz.guiChou": "\u7678\u4E11",
      "jz.jiaYin": "\u7532\u5BC5",
      "jz.yiMao": "\u4E59\u536F",
      "jz.bingChen": "\u4E19\u8FB0",
      "jz.dingSi": "\u4E01\u5DF3",
      "jz.wuWu": "\u620A\u5348",
      "jz.jiWei": "\u5DF1\u672A",
      "jz.gengShen": "\u5E9A\u7533",
      "jz.xinYou": "\u8F9B\u9149",
      "jz.renXu": "\u58EC\u620C",
      "jz.guiHai": "\u7678\u4EA5",
      "sx.rat": "\u9F20",
      "sx.ox": "\u725B",
      "sx.tiger": "\u864E",
      "sx.rabbit": "\u5154",
      "sx.dragon": "\u9F99",
      "sx.snake": "\u86C7",
      "sx.horse": "\u9A6C",
      "sx.goat": "\u7F8A",
      "sx.monkey": "\u7334",
      "sx.rooster": "\u9E21",
      "sx.dog": "\u72D7",
      "sx.pig": "\u732A",
      "dw.long": "\u9F99",
      "dw.niu": "\u725B",
      "dw.gou": "\u72D7",
      "dw.yang": "\u7F8A",
      "dw.tu": "\u5154",
      "dw.shu": "\u9F20",
      "dw.ji": "\u9E21",
      "dw.ma": "\u9A6C",
      "dw.hu": "\u864E",
      "dw.zhu": "\u732A",
      "dw.hou": "\u7334",
      "dw.she": "\u86C7",
      "dw.huLi": "\u72D0",
      "dw.yan": "\u71D5",
      "dw.bao": "\u8C79",
      "dw.yuan": "\u733F",
      "dw.yin": "\u8693",
      "dw.lu": "\u9E7F",
      "dw.wu": "\u4E4C",
      "dw.jiao": "\u86DF",
      "dw.lang": "\u72FC",
      "dw.fu": "\u8760",
      "dw.zhang": "\u7350",
      "dw.xu": "\u735D",
      "dw.xie": "\u736C",
      "dw.han": "\u72B4",
      "dw.he": "\u8C89",
      "dw.zhi": "\u5F58",
      "wx.jin": "\u91D1",
      "wx.mu": "\u6728",
      "wx.shui": "\u6C34",
      "wx.huo": "\u706B",
      "wx.tu": "\u571F",
      "wx.ri": "\u65E5",
      "wx.yue": "\u6708",
      "n.zero": "\u3007",
      "n.one": "\u4E00",
      "n.two": "\u4E8C",
      "n.three": "\u4E09",
      "n.four": "\u56DB",
      "n.five": "\u4E94",
      "n.six": "\u516D",
      "n.seven": "\u4E03",
      "n.eight": "\u516B",
      "n.nine": "\u4E5D",
      "n.ten": "\u5341",
      "n.eleven": "\u5341\u4E00",
      "n.twelve": "\u5341\u4E8C",
      "d.one": "\u521D\u4E00",
      "d.two": "\u521D\u4E8C",
      "d.three": "\u521D\u4E09",
      "d.four": "\u521D\u56DB",
      "d.five": "\u521D\u4E94",
      "d.six": "\u521D\u516D",
      "d.seven": "\u521D\u4E03",
      "d.eight": "\u521D\u516B",
      "d.nine": "\u521D\u4E5D",
      "d.ten": "\u521D\u5341",
      "d.eleven": "\u5341\u4E00",
      "d.twelve": "\u5341\u4E8C",
      "d.thirteen": "\u5341\u4E09",
      "d.fourteen": "\u5341\u56DB",
      "d.fifteen": "\u5341\u4E94",
      "d.sixteen": "\u5341\u516D",
      "d.seventeen": "\u5341\u4E03",
      "d.eighteen": "\u5341\u516B",
      "d.nighteen": "\u5341\u4E5D",
      "d.twenty": "\u4E8C\u5341",
      "d.twentyOne": "\u5EFF\u4E00",
      "d.twentyTwo": "\u5EFF\u4E8C",
      "d.twentyThree": "\u5EFF\u4E09",
      "d.twentyFour": "\u5EFF\u56DB",
      "d.twentyFive": "\u5EFF\u4E94",
      "d.twentySix": "\u5EFF\u516D",
      "d.twentySeven": "\u5EFF\u4E03",
      "d.twentyEight": "\u5EFF\u516B",
      "d.twentyNine": "\u5EFF\u4E5D",
      "d.thirty": "\u4E09\u5341",
      "m.one": "\u6B63",
      "m.two": "\u4E8C",
      "m.three": "\u4E09",
      "m.four": "\u56DB",
      "m.five": "\u4E94",
      "m.six": "\u516D",
      "m.seven": "\u4E03",
      "m.eight": "\u516B",
      "m.nine": "\u4E5D",
      "m.ten": "\u5341",
      "m.eleven": "\u51AC",
      "m.twelve": "\u814A",
      "w.sun": "\u65E5",
      "w.mon": "\u4E00",
      "w.tues": "\u4E8C",
      "w.wed": "\u4E09",
      "w.thur": "\u56DB",
      "w.fri": "\u4E94",
      "w.sat": "\u516D",
      "xz.aries": "\u767D\u7F8A",
      "xz.taurus": "\u91D1\u725B",
      "xz.gemini": "\u53CC\u5B50",
      "xz.cancer": "\u5DE8\u87F9",
      "xz.leo": "\u72EE\u5B50",
      "xz.virgo": "\u5904\u5973",
      "xz.libra": "\u5929\u79E4",
      "xz.scorpio": "\u5929\u874E",
      "xz.sagittarius": "\u5C04\u624B",
      "xz.capricornus": "\u6469\u7FAF",
      "xz.aquarius": "\u6C34\u74F6",
      "xz.pisces": "\u53CC\u9C7C",
      "bg.qian": "\u4E7E",
      "bg.kun": "\u5764",
      "bg.zhen": "\u9707",
      "bg.xun": "\u5DFD",
      "bg.kan": "\u574E",
      "bg.li": "\u79BB",
      "bg.gen": "\u826E",
      "bg.dui": "\u5151",
      "ps.center": "\u4E2D",
      "ps.dong": "\u4E1C",
      "ps.nan": "\u5357",
      "ps.xi": "\u897F",
      "ps.bei": "\u5317",
      "ps.zhong": "\u4E2D\u5BAB",
      "ps.zhengDong": "\u6B63\u4E1C",
      "ps.zhengNan": "\u6B63\u5357",
      "ps.zhengXi": "\u6B63\u897F",
      "ps.zhengBei": "\u6B63\u5317",
      "ps.dongBei": "\u4E1C\u5317",
      "ps.dongNan": "\u4E1C\u5357",
      "ps.xiBei": "\u897F\u5317",
      "ps.xiNan": "\u897F\u5357",
      "ps.wai": "\u5916",
      "ps.fangNei": "\u623F\u5185",
      "jq.dongZhi": "\u51AC\u81F3",
      "jq.xiaoHan": "\u5C0F\u5BD2",
      "jq.daHan": "\u5927\u5BD2",
      "jq.liChun": "\u7ACB\u6625",
      "jq.yuShui": "\u96E8\u6C34",
      "jq.jingZhe": "\u60CA\u86F0",
      "jq.chunFen": "\u6625\u5206",
      "jq.qingMing": "\u6E05\u660E",
      "jq.guYu": "\u8C37\u96E8",
      "jq.liXia": "\u7ACB\u590F",
      "jq.xiaoMan": "\u5C0F\u6EE1",
      "jq.mangZhong": "\u8292\u79CD",
      "jq.xiaZhi": "\u590F\u81F3",
      "jq.xiaoShu": "\u5C0F\u6691",
      "jq.daShu": "\u5927\u6691",
      "jq.liQiu": "\u7ACB\u79CB",
      "jq.chuShu": "\u5904\u6691",
      "jq.baiLu": "\u767D\u9732",
      "jq.qiuFen": "\u79CB\u5206",
      "jq.hanLu": "\u5BD2\u9732",
      "jq.shuangJiang": "\u971C\u964D",
      "jq.liDong": "\u7ACB\u51AC",
      "jq.xiaoXue": "\u5C0F\u96EA",
      "jq.daXue": "\u5927\u96EA",
      "sn.qingLong": "\u9752\u9F99",
      "sn.baiHu": "\u767D\u864E",
      "sn.zhuQue": "\u6731\u96C0",
      "sn.xuanWu": "\u7384\u6B66",
      "sn.mingTang": "\u660E\u5802",
      "sn.tianXing": "\u5929\u5211",
      "sn.tianDe": "\u5929\u5FB7",
      "sn.jinKui": "\u91D1\u532E",
      "sn.yuTang": "\u7389\u5802",
      "sn.siMing": "\u53F8\u547D",
      "sn.tianLao": "\u5929\u7262",
      "sn.gouChen": "\u52FE\u9648",
      "sn.tianEn": "\u5929\u6069",
      "sn.muCang": "\u6BCD\u4ED3",
      "sn.shiYang": "\u65F6\u9633",
      "sn.shengQi": "\u751F\u6C14",
      "sn.yiHou": "\u76CA\u540E",
      "sn.zaiSha": "\u707E\u715E",
      "sn.tianHuo": "\u5929\u706B",
      "sn.siJi": "\u56DB\u5FCC",
      "sn.baLong": "\u516B\u9F99",
      "sn.fuRi": "\u590D\u65E5",
      "sn.xuShi": "\u7EED\u4E16",
      "sn.yueSha": "\u6708\u715E",
      "sn.yueXu": "\u6708\u865A",
      "sn.xueZhi": "\u8840\u652F",
      "sn.tianZei": "\u5929\u8D3C",
      "sn.wuXu": "\u4E94\u865A",
      "sn.tuFu": "\u571F\u7B26",
      "sn.guiJi": "\u5F52\u5FCC",
      "sn.xueJi": "\u8840\u5FCC",
      "sn.yueDe": "\u6708\u5FB7",
      "sn.yueEn": "\u6708\u6069",
      "sn.siXiang": "\u56DB\u76F8",
      "sn.wangRi": "\u738B\u65E5",
      "sn.tianCang": "\u5929\u4ED3",
      "sn.buJiang": "\u4E0D\u5C06",
      "sn.wuHe": "\u4E94\u5408",
      "sn.mingFeiDui": "\u9E23\u5420\u5BF9",
      "sn.yueJian": "\u6708\u5EFA",
      "sn.xiaoShi": "\u5C0F\u65F6",
      "sn.tuHu": "\u571F\u5E9C",
      "sn.wangWang": "\u5F80\u4EA1",
      "sn.yaoAn": "\u8981\u5B89",
      "sn.siShen": "\u6B7B\u795E",
      "sn.tianMa": "\u5929\u9A6C",
      "sn.jiuHu": "\u4E5D\u864E",
      "sn.qiNiao": "\u4E03\u9E1F",
      "sn.liuShe": "\u516D\u86C7",
      "sn.guanRi": "\u5B98\u65E5",
      "sn.jiQi": "\u5409\u671F",
      "sn.yuYu": "\u7389\u5B87",
      "sn.daShi": "\u5927\u65F6",
      "sn.daBai": "\u5927\u8D25",
      "sn.xianChi": "\u54B8\u6C60",
      "sn.shouRi": "\u5B88\u65E5",
      "sn.tianWu": "\u5929\u5DEB",
      "sn.fuDe": "\u798F\u5FB7",
      "sn.liuYi": "\u516D\u4EEA",
      "sn.jinTang": "\u91D1\u5802",
      "sn.yanDui": "\u538C\u5BF9",
      "sn.zhaoYao": "\u62DB\u6447",
      "sn.jiuKong": "\u4E5D\u7A7A",
      "sn.jiuKan": "\u4E5D\u574E",
      "sn.jiuJiao": "\u4E5D\u7126",
      "sn.xiangRi": "\u76F8\u65E5",
      "sn.baoGuang": "\u5B9D\u5149",
      "sn.tianGang": "\u5929\u7F61",
      "sn.yueXing": "\u6708\u5211",
      "sn.yueHai": "\u6708\u5BB3",
      "sn.youHuo": "\u6E38\u7978",
      "sn.chongRi": "\u91CD\u65E5",
      "sn.shiDe": "\u65F6\u5FB7",
      "sn.minRi": "\u6C11\u65E5",
      "sn.sanHe": "\u4E09\u5408",
      "sn.linRi": "\u4E34\u65E5",
      "sn.shiYin": "\u65F6\u9634",
      "sn.mingFei": "\u9E23\u5420",
      "sn.siQi": "\u6B7B\u6C14",
      "sn.diNang": "\u5730\u56CA",
      "sn.yueDeHe": "\u6708\u5FB7\u5408",
      "sn.jingAn": "\u656C\u5B89",
      "sn.puHu": "\u666E\u62A4",
      "sn.jieShen": "\u89E3\u795E",
      "sn.xiaoHao": "\u5C0F\u8017",
      "sn.tianDeHe": "\u5929\u5FB7\u5408",
      "sn.yueKong": "\u6708\u7A7A",
      "sn.yiMa": "\u9A7F\u9A6C",
      "sn.tianHou": "\u5929\u540E",
      "sn.chuShen": "\u9664\u795E",
      "sn.yuePo": "\u6708\u7834",
      "sn.daHao": "\u5927\u8017",
      "sn.wuLi": "\u4E94\u79BB",
      "sn.yinDe": "\u9634\u5FB7",
      "sn.fuSheng": "\u798F\u751F",
      "sn.tianLi": "\u5929\u540F",
      "sn.zhiSi": "\u81F4\u6B7B",
      "sn.yuanWu": "\u5143\u6B66",
      "sn.yangDe": "\u9633\u5FB7",
      "sn.tianXi": "\u5929\u559C",
      "sn.tianYi": "\u5929\u533B",
      "sn.yueYan": "\u6708\u538C",
      "sn.diHuo": "\u5730\u706B",
      "sn.fourHit": "\u56DB\u51FB",
      "sn.daSha": "\u5927\u715E",
      "sn.daHui": "\u5927\u4F1A",
      "sn.tianYuan": "\u5929\u613F",
      "sn.liuHe": "\u516D\u5408",
      "sn.wuFu": "\u4E94\u5BCC",
      "sn.shengXin": "\u5723\u5FC3",
      "sn.heKui": "\u6CB3\u9B41",
      "sn.jieSha": "\u52AB\u715E",
      "sn.siQiong": "\u56DB\u7A77",
      "sn.chuShuiLong": "\u89E6\u6C34\u9F99",
      "sn.baFeng": "\u516B\u98CE",
      "sn.tianShe": "\u5929\u8D66",
      "sn.wuMu": "\u4E94\u5893",
      "sn.baZhuan": "\u516B\u4E13",
      "sn.yinCuo": "\u9634\u9519",
      "sn.siHao": "\u56DB\u8017",
      "sn.yangCuo": "\u9633\u9519",
      "sn.siFei": "\u56DB\u5E9F",
      "sn.sanYin": "\u4E09\u9634",
      "sn.xiaoHui": "\u5C0F\u4F1A",
      "sn.yinDaoChongYang": "\u9634\u9053\u51B2\u9633",
      "sn.danYin": "\u5355\u9634",
      "sn.guChen": "\u5B64\u8FB0",
      "sn.yinWei": "\u9634\u4F4D",
      "sn.xingHen": "\u884C\u72E0",
      "sn.liaoLi": "\u4E86\u623E",
      "sn.jueYin": "\u7EDD\u9634",
      "sn.chunYang": "\u7EAF\u9633",
      "sn.suiBo": "\u5C81\u8584",
      "sn.yinYangJiaoPo": "\u9634\u9633\u4EA4\u7834",
      "sn.yinYangJuCuo": "\u9634\u9633\u4FF1\u9519",
      "sn.yinYangJiChong": "\u9634\u9633\u51FB\u51B2",
      "sn.zhuZhen": "\u9010\u9635",
      "sn.yangCuoYinChong": "\u9633\u9519\u9634\u51B2",
      "sn.qiFu": "\u4E03\u7B26",
      "sn.tianGou": "\u5929\u72D7",
      "sn.chengRi": "\u6210\u65E5",
      "sn.tianFu": "\u5929\u7B26",
      "sn.guYang": "\u5B64\u9633",
      "sn.jueYang": "\u7EDD\u9633",
      "sn.chunYin": "\u7EAF\u9634",
      "sn.yinShen": "\u9634\u795E",
      "sn.jieChu": "\u89E3\u9664",
      "sn.yangPoYinChong": "\u9633\u7834\u9634\u51B2",
      "ss.biJian": "\u6BD4\u80A9",
      "ss.jieCai": "\u52AB\u8D22",
      "ss.shiShen": "\u98DF\u795E",
      "ss.shangGuan": "\u4F24\u5B98",
      "ss.pianCai": "\u504F\u8D22",
      "ss.zhengCai": "\u6B63\u8D22",
      "ss.qiSha": "\u4E03\u6740",
      "ss.zhengGuan": "\u6B63\u5B98",
      "ss.pianYin": "\u504F\u5370",
      "ss.zhengYin": "\u6B63\u5370",
      "s.none": "\u65E0",
      "s.huangDao": "\u9EC4\u9053",
      "s.heiDao": "\u9ED1\u9053",
      "s.goodLuck": "\u5409",
      "s.badLuck": "\u51F6",
      "s.yin": "\u9634",
      "s.yang": "\u9633",
      "s.white": "\u767D",
      "s.black": "\u9ED1",
      "s.blue": "\u78A7",
      "s.green": "\u7EFF",
      "s.yellow": "\u9EC4",
      "s.red": "\u8D64",
      "s.purple": "\u7D2B",
      "jr.chuXi": "\u9664\u5915",
      "jr.chunJie": "\u6625\u8282",
      "jr.yuanXiao": "\u5143\u5BB5\u8282",
      "jr.longTou": "\u9F99\u5934\u8282",
      "jr.duanWu": "\u7AEF\u5348\u8282",
      "jr.qiXi": "\u4E03\u5915\u8282",
      "jr.zhongQiu": "\u4E2D\u79CB\u8282",
      "jr.chongYang": "\u91CD\u9633\u8282",
      "jr.laBa": "\u814A\u516B\u8282",
      "jr.yuanDan": "\u5143\u65E6\u8282",
      "jr.qingRen": "\u60C5\u4EBA\u8282",
      "jr.fuNv": "\u5987\u5973\u8282",
      "jr.zhiShu": "\u690D\u6811\u8282",
      "jr.xiaoFei": "\u6D88\u8D39\u8005\u6743\u76CA\u65E5",
      "jr.wuYi": "\u52B3\u52A8\u8282",
      "jr.qingNian": "\u9752\u5E74\u8282",
      "jr.erTong": "\u513F\u7AE5\u8282",
      "jr.yuRen": "\u611A\u4EBA\u8282",
      "jr.jianDang": "\u5EFA\u515A\u8282",
      "jr.jianJun": "\u5EFA\u519B\u8282",
      "jr.jiaoShi": "\u6559\u5E08\u8282",
      "jr.guoQing": "\u56FD\u5E86\u8282",
      "jr.wanShengYe": "\u4E07\u5723\u8282\u524D\u591C",
      "jr.wanSheng": "\u4E07\u5723\u8282",
      "jr.pingAn": "\u5E73\u5B89\u591C",
      "jr.shengDan": "\u5723\u8BDE\u8282",
      "ds.changSheng": "\u957F\u751F",
      "ds.muYu": "\u6C90\u6D74",
      "ds.guanDai": "\u51A0\u5E26",
      "ds.linGuan": "\u4E34\u5B98",
      "ds.diWang": "\u5E1D\u65FA",
      "ds.shuai": "\u8870",
      "ds.bing": "\u75C5",
      "ds.si": "\u6B7B",
      "ds.mu": "\u5893",
      "ds.jue": "\u7EDD",
      "ds.tai": "\u80CE",
      "ds.yang": "\u517B",
      "h.first": "\u521D\u5019",
      "h.second": "\u4E8C\u5019",
      "h.third": "\u4E09\u5019",
      "h.qiuYinJie": "\u86AF\u8693\u7ED3",
      "h.miJiao": "\u9E8B\u89D2\u89E3",
      "h.shuiQuan": "\u6C34\u6CC9\u52A8",
      "h.yanBei": "\u96C1\u5317\u4E61",
      "h.queShi": "\u9E4A\u59CB\u5DE2",
      "h.zhiShi": "\u96C9\u59CB\u96CA",
      "h.jiShi": "\u9E21\u59CB\u4E73",
      "h.zhengNiao": "\u5F81\u9E1F\u5389\u75BE",
      "h.shuiZe": "\u6C34\u6CFD\u8179\u575A",
      "h.dongFeng": "\u4E1C\u98CE\u89E3\u51BB",
      "h.zheChongShiZhen": "\u86F0\u866B\u59CB\u632F",
      "h.yuZhi": "\u9C7C\u965F\u8D1F\u51B0",
      "h.taJi": "\u736D\u796D\u9C7C",
      "h.houYan": "\u5019\u96C1\u5317",
      "h.caoMuMengDong": "\u8349\u6728\u840C\u52A8",
      "h.taoShi": "\u6843\u59CB\u534E",
      "h.cangGeng": "\u4ED3\u5E9A\u9E23",
      "h.yingHua": "\u9E70\u5316\u4E3A\u9E20",
      "h.xuanNiaoZhi": "\u7384\u9E1F\u81F3",
      "h.leiNai": "\u96F7\u4E43\u53D1\u58F0",
      "h.shiDian": "\u59CB\u7535",
      "h.tongShi": "\u6850\u59CB\u534E",
      "h.tianShu": "\u7530\u9F20\u5316\u4E3A\u9D3D",
      "h.hongShi": "\u8679\u59CB\u89C1",
      "h.pingShi": "\u840D\u59CB\u751F",
      "h.mingJiu": "\u9E23\u9E20\u62C2\u5176\u7FBD",
      "h.daiSheng": "\u6234\u80DC\u964D\u4E8E\u6851",
      "h.louGuo": "\u877C\u8748\u9E23",
      "h.qiuYinChu": "\u86AF\u8693\u51FA",
      "h.wangGua": "\u738B\u74DC\u751F",
      "h.kuCai": "\u82E6\u83DC\u79C0",
      "h.miCao": "\u9761\u8349\u6B7B",
      "h.maiQiu": "\u9EA6\u79CB\u81F3",
      "h.tangLang": "\u87B3\u8782\u751F",
      "h.juShi": "\u9D59\u59CB\u9E23",
      "h.fanShe": "\u53CD\u820C\u65E0\u58F0",
      "h.luJia": "\u9E7F\u89D2\u89E3",
      "h.tiaoShi": "\u8729\u59CB\u9E23",
      "h.banXia": "\u534A\u590F\u751F",
      "h.wenFeng": "\u6E29\u98CE\u81F3",
      "h.xiShuai": "\u87CB\u87C0\u5C45\u58C1",
      "h.yingShi": "\u9E70\u59CB\u631A",
      "h.fuCao": "\u8150\u8349\u4E3A\u8424",
      "h.tuRun": "\u571F\u6DA6\u6EBD\u6691",
      "h.daYu": "\u5927\u96E8\u884C\u65F6",
      "h.liangFeng": "\u51C9\u98CE\u81F3",
      "h.baiLu": "\u767D\u9732\u964D",
      "h.hanChan": "\u5BD2\u8749\u9E23",
      "h.yingNai": "\u9E70\u4E43\u796D\u9E1F",
      "h.tianDi": "\u5929\u5730\u59CB\u8083",
      "h.heNai": "\u79BE\u4E43\u767B",
      "h.hongYanLai": "\u9E3F\u96C1\u6765",
      "h.xuanNiaoGui": "\u7384\u9E1F\u5F52",
      "h.qunNiao": "\u7FA4\u9E1F\u517B\u7F9E",
      "h.leiShi": "\u96F7\u59CB\u6536\u58F0",
      "h.zheChongPiHu": "\u86F0\u866B\u576F\u6237",
      "h.shuiShiHe": "\u6C34\u59CB\u6DB8",
      "h.hongYanLaiBin": "\u9E3F\u96C1\u6765\u5BBE",
      "h.queRu": "\u96C0\u5165\u5927\u6C34\u4E3A\u86E4",
      "h.juYou": "\u83CA\u6709\u9EC4\u82B1",
      "h.caiNai": "\u8C7A\u4E43\u796D\u517D",
      "h.caoMuHuangLuo": "\u8349\u6728\u9EC4\u843D",
      "h.zheChongXianFu": "\u86F0\u866B\u54B8\u4FEF",
      "h.shuiShiBing": "\u6C34\u59CB\u51B0",
      "h.diShi": "\u5730\u59CB\u51BB",
      "h.zhiRu": "\u96C9\u5165\u5927\u6C34\u4E3A\u8703",
      "h.hongCang": "\u8679\u85CF\u4E0D\u89C1",
      "h.tianQi": "\u5929\u6C14\u4E0A\u5347\u5730\u6C14\u4E0B\u964D",
      "h.biSe": "\u95ED\u585E\u800C\u6210\u51AC",
      "h.heDan": "\u9E56\u9D20\u4E0D\u9E23",
      "h.huShi": "\u864E\u59CB\u4EA4",
      "h.liTing": "\u8354\u633A\u51FA",
      "ts.zhan": "\u5360",
      "ts.hu": "\u6237",
      "ts.win": "\u7A97",
      "ts.fang": "\u623F",
      "ts.chuang": "\u5E8A",
      "ts.lu": "\u7089",
      "ts.zao": "\u7076",
      "ts.dui": "\u7893",
      "ts.mo": "\u78E8",
      "ts.xi": "\u6816",
      "ts.chu": "\u53A8",
      "ts.ce": "\u5395",
      "ts.cang": "\u4ED3",
      "ts.cangKu": "\u4ED3\u5E93",
      "ts.daMen": "\u5927\u95E8",
      "ts.men": "\u95E8",
      "ts.tang": "\u5802",
      "ly.xianSheng": "\u5148\u80DC",
      "ly.xianFu": "\u5148\u8D1F",
      "ly.youYin": "\u53CB\u5F15",
      "ly.foMie": "\u4F5B\u706D",
      "ly.daAn": "\u5927\u5B89",
      "ly.chiKou": "\u8D64\u53E3",
      "yj.jiSi": "\u796D\u7940",
      "yj.qiFu": "\u7948\u798F",
      "yj.qiuSi": "\u6C42\u55E3",
      "yj.kaiGuang": "\u5F00\u5149",
      "yj.suHui": "\u5851\u7ED8",
      "yj.qiJiao": "\u9F50\u91AE",
      "yj.zhaiJiao": "\u658B\u91AE",
      "yj.muYu": "\u6C90\u6D74",
      "yj.chouShen": "\u916C\u795E",
      "yj.zaoMiao": "\u9020\u5E99",
      "yj.siZhao": "\u7940\u7076",
      "yj.fenXiang": "\u711A\u9999",
      "yj.xieTu": "\u8C22\u571F",
      "yj.chuHuo": "\u51FA\u706B",
      "yj.diaoKe": "\u96D5\u523B",
      "yj.jiaQu": "\u5AC1\u5A36",
      "yj.DingHun": "\u8BA2\u5A5A",
      "yj.naCai": "\u7EB3\u91C7",
      "yj.wenMing": "\u95EE\u540D",
      "yj.naXu": "\u7EB3\u5A7F",
      "yj.guiNing": "\u5F52\u5B81",
      "yj.anChuang": "\u5B89\u5E8A",
      "yj.heZhang": "\u5408\u5E10",
      "yj.guanJi": "\u51A0\u7B04",
      "yj.dingMeng": "\u8BA2\u76DF",
      "yj.jinRenKou": "\u8FDB\u4EBA\u53E3",
      "yj.caiYi": "\u88C1\u8863",
      "yj.wanMian": "\u633D\u9762",
      "yj.kaiRong": "\u5F00\u5BB9",
      "yj.xiuFen": "\u4FEE\u575F",
      "yj.qiZuan": "\u542F\u94BB",
      "yj.poTu": "\u7834\u571F",
      "yj.anZang": "\u5B89\u846C",
      "yj.liBei": "\u7ACB\u7891",
      "yj.chengFu": "\u6210\u670D",
      "yj.chuFu": "\u9664\u670D",
      "yj.kaiShengFen": "\u5F00\u751F\u575F",
      "yj.heShouMu": "\u5408\u5BFF\u6728",
      "yj.ruLian": "\u5165\u6B93",
      "yj.yiJiu": "\u79FB\u67E9",
      "yj.puDu": "\u666E\u6E21",
      "yj.ruZhai": "\u5165\u5B85",
      "yj.anXiang": "\u5B89\u9999",
      "yj.anMen": "\u5B89\u95E8",
      "yj.xiuZao": "\u4FEE\u9020",
      "yj.qiJi": "\u8D77\u57FA",
      "yj.dongTu": "\u52A8\u571F",
      "yj.shangLiang": "\u4E0A\u6881",
      "yj.shuZhu": "\u7AD6\u67F1",
      "yj.kaiJing": "\u5F00\u4E95\u5F00\u6C60",
      "yj.zuoBei": "\u4F5C\u9642\u653E\u6C34",
      "yj.chaiXie": "\u62C6\u5378",
      "yj.poWu": "\u7834\u5C4B",
      "yj.huaiYuan": "\u574F\u57A3",
      "yj.buYuan": "\u8865\u57A3",
      "yj.faMuZuoLiang": "\u4F10\u6728\u505A\u6881",
      "yj.zuoZhao": "\u4F5C\u7076",
      "yj.jieChu": "\u89E3\u9664",
      "yj.kaiZhuYan": "\u5F00\u67F1\u773C",
      "yj.chuanPing": "\u7A7F\u5C4F\u6247\u67B6",
      "yj.gaiWuHeJi": "\u76D6\u5C4B\u5408\u810A",
      "yj.kaiCe": "\u5F00\u5395",
      "yj.zaoCang": "\u9020\u4ED3",
      "yj.saiXue": "\u585E\u7A74",
      "yj.pingZhi": "\u5E73\u6CBB\u9053\u6D82",
      "yj.zaoQiao": "\u9020\u6865",
      "yj.zuoCe": "\u4F5C\u5395",
      "yj.zhuDi": "\u7B51\u5824",
      "yj.kaiChi": "\u5F00\u6C60",
      "yj.faMu": "\u4F10\u6728",
      "yj.kaiQu": "\u5F00\u6E20",
      "yj.jueJing": "\u6398\u4E95",
      "yj.saoShe": "\u626B\u820D",
      "yj.fangShui": "\u653E\u6C34",
      "yj.zaoWu": "\u9020\u5C4B",
      "yj.heJi": "\u5408\u810A",
      "yj.zaoChuChou": "\u9020\u755C\u7A20",
      "yj.xiuMen": "\u4FEE\u95E8",
      "yj.dingSang": "\u5B9A\u78C9",
      "yj.zuoLiang": "\u4F5C\u6881",
      "yj.xiuShi": "\u4FEE\u9970\u57A3\u5899",
      "yj.jiaMa": "\u67B6\u9A6C",
      "yj.kaiShi": "\u5F00\u5E02",
      "yj.guaBian": "\u6302\u533E",
      "yj.naChai": "\u7EB3\u8D22",
      "yj.qiuCai": "\u6C42\u8D22",
      "yj.kaiCang": "\u5F00\u4ED3",
      "yj.maiChe": "\u4E70\u8F66",
      "yj.zhiChan": "\u7F6E\u4EA7",
      "yj.guYong": "\u96C7\u4F63",
      "yj.chuHuoCai": "\u51FA\u8D27\u8D22",
      "yj.anJiXie": "\u5B89\u673A\u68B0",
      "yj.zaoCheQi": "\u9020\u8F66\u5668",
      "yj.jingLuo": "\u7ECF\u7EDC",
      "yj.yunNiang": "\u915D\u917F",
      "yj.zuoRan": "\u4F5C\u67D3",
      "yj.guZhu": "\u9F13\u94F8",
      "yj.zaoChuan": "\u9020\u8239",
      "yj.geMi": "\u5272\u871C",
      "yj.zaiZhong": "\u683D\u79CD",
      "yj.quYu": "\u53D6\u6E14",
      "yj.jieWang": "\u7ED3\u7F51",
      "yj.muYang": "\u7267\u517B",
      "yj.anDuiWei": "\u5B89\u7893\u78D1",
      "yj.xiYi": "\u4E60\u827A",
      "yj.ruXue": "\u5165\u5B66",
      "yj.liFa": "\u7406\u53D1",
      "yj.tanBing": "\u63A2\u75C5",
      "yj.jianGui": "\u89C1\u8D35",
      "yj.chengChuan": "\u4E58\u8239",
      "yj.duShui": "\u6E21\u6C34",
      "yj.zhenJiu": "\u9488\u7078",
      "yj.chuXing": "\u51FA\u884C",
      "yj.yiXi": "\u79FB\u5F99",
      "yj.fenJu": "\u5206\u5C45",
      "yj.TiTou": "\u5243\u5934",
      "yj.zhengShou": "\u6574\u624B\u8DB3\u7532",
      "yj.naChu": "\u7EB3\u755C",
      "yj.buZhuo": "\u6355\u6349",
      "yj.tianLie": "\u754B\u730E",
      "yj.jiaoNiuMa": "\u6559\u725B\u9A6C",
      "yj.huiQinYou": "\u4F1A\u4EB2\u53CB",
      "yj.fuRen": "\u8D74\u4EFB",
      "yj.qiuYi": "\u6C42\u533B",
      "yj.zhiBing": "\u6CBB\u75C5",
      "yj.ciSong": "\u8BCD\u8BBC",
      "yj.qiJiDongTu": "\u8D77\u57FA\u52A8\u571F",
      "yj.poWuHuaiYuan": "\u7834\u5C4B\u574F\u57A3",
      "yj.gaiWu": "\u76D6\u5C4B",
      "yj.zaoCangKu": "\u9020\u4ED3\u5E93",
      "yj.liQuanJiaoYi": "\u7ACB\u5238\u4EA4\u6613",
      "yj.jiaoYi": "\u4EA4\u6613",
      "yj.liQuan": "\u7ACB\u5238",
      "yj.anJi": "\u5B89\u673A",
      "yj.huiYou": "\u4F1A\u53CB",
      "yj.qiuYiLiaoBing": "\u6C42\u533B\u7597\u75C5",
      "yj.zhuShi": "\u8BF8\u4E8B\u4E0D\u5B9C",
      "yj.yuShi": "\u9980\u4E8B\u52FF\u53D6",
      "yj.xingSang": "\u884C\u4E27",
      "yj.duanYi": "\u65AD\u8681",
      "yj.guiXiu": "\u5F52\u5CAB",
      "xx.bi": "\u6BD5",
      "xx.yi": "\u7FFC",
      "xx.ji": "\u7B95",
      "xx.kui": "\u594E",
      "xx.gui": "\u9B3C",
      "xx.di": "\u6C10",
      "xx.xu": "\u865A",
      "xx.wei": "\u5371",
      "xx.zi": "\u89DC",
      "xx.zhen": "\u8F78",
      "xx.dou": "\u6597",
      "xx.lou": "\u5A04",
      "xx.liu": "\u67F3",
      "xx.fang": "\u623F",
      "xx.xin": "\u5FC3",
      "xx.shi": "\u5BA4",
      "xx.can": "\u53C2",
      "xx.jiao": "\u89D2",
      "xx.niu": "\u725B",
      "xx.vei": "\u80C3",
      "xx.xing": "\u661F",
      "xx.zhang": "\u5F20",
      "xx.tail": "\u5C3E",
      "xx.qiang": "\u58C1",
      "xx.jing": "\u4E95",
      "xx.kang": "\u4EA2",
      "xx.nv": "\u5973",
      "xx.mao": "\u6634",
      "sz.chun": "\u6625",
      "sz.xia": "\u590F",
      "sz.qiu": "\u79CB",
      "sz.dong": "\u51AC",
      "od.first": "\u5B5F",
      "od.second": "\u4EF2",
      "od.third": "\u5B63",
      "yx.shuo": "\u6714",
      "yx.jiShuo": "\u65E2\u6714",
      "yx.eMeiXin": "\u86FE\u7709\u65B0",
      "yx.eMei": "\u86FE\u7709",
      "yx.xi": "\u5915",
      "yx.shangXian": "\u4E0A\u5F26",
      "yx.jiuYe": "\u4E5D\u591C",
      "yx.night": "\u5BB5",
      "yx.jianYingTu": "\u6E10\u76C8\u51F8",
      "yx.xiaoWang": "\u5C0F\u671B",
      "yx.wang": "\u671B",
      "yx.jiWang": "\u65E2\u671B",
      "yx.liDai": "\u7ACB\u5F85",
      "yx.juDai": "\u5C45\u5F85",
      "yx.qinDai": "\u5BDD\u5F85",
      "yx.gengDai": "\u66F4\u5F85",
      "yx.jianKuiTu": "\u6E10\u4E8F\u51F8",
      "yx.xiaXian": "\u4E0B\u5F26",
      "yx.youMing": "\u6709\u660E",
      "yx.eMeiCan": "\u86FE\u7709\u6B8B",
      "yx.can": "\u6B8B",
      "yx.xiao": "\u6653",
      "yx.hui": "\u6666",
      "ny.sangZhe": "\u6851\u67D8",
      "ny.baiLa": "\u767D\u8721",
      "ny.yangLiu": "\u6768\u67F3",
      "ny.jinBo": "\u91D1\u7B94",
      "ny.haiZhong": "\u6D77\u4E2D",
      "ny.daHai": "\u5927\u6D77",
      "ny.shaZhong": "\u6C99\u4E2D",
      "ny.luZhong": "\u7089\u4E2D",
      "ny.shanXia": "\u5C71\u4E0B",
      "ny.daLin": "\u5927\u6797",
      "ny.pingDi": "\u5E73\u5730",
      "ny.luPang": "\u8DEF\u65C1",
      "ny.biShang": "\u58C1\u4E0A",
      "ny.jianFeng": "\u5251\u950B",
      "ny.shanTou": "\u5C71\u5934",
      "ny.fuDeng": "\u8986\u706F",
      "ny.jianXia": "\u6DA7\u4E0B",
      "ny.tianHe": "\u5929\u6CB3",
      "ny.chengTou": "\u57CE\u5934",
      "ny.daYi": "\u5927\u9A7F",
      "ny.chaiChuan": "\u9497\u948F",
      "ny.quanZhong": "\u6CC9\u4E2D",
      "ny.daXi": "\u5927\u6EAA",
      "ny.wuShang": "\u5C4B\u4E0A",
      "ny.piLi": "\u9739\u96F3",
      "ny.tianShang": "\u5929\u4E0A",
      "ny.songBo": "\u677E\u67CF",
      "ny.shiLiu": "\u77F3\u69B4",
      "ny.changLiu": "\u957F\u6D41"
    },
    "en": {
      "tg.jia": "Jia",
      "tg.yi": "Yi",
      "tg.bing": "Bing",
      "tg.ding": "Ding",
      "tg.wu": "Wu",
      "tg.ji": "Ji",
      "tg.geng": "Geng",
      "tg.xin": "Xin",
      "tg.ren": "Ren",
      "tg.gui": "Gui",
      "dz.zi": "Zi",
      "dz.chou": "Chou",
      "dz.yin": "Yin",
      "dz.mao": "Mao",
      "dz.chen": "Chen",
      "dz.si": "Si",
      "dz.wu": "Wu",
      "dz.wei": "Wei",
      "dz.shen": "Shen",
      "dz.you": "You",
      "dz.xu": "Xu",
      "dz.hai": "Hai",
      "zx.jian": "Build",
      "zx.chu": "Remove",
      "zx.man": "Full",
      "zx.ping": "Flat",
      "zx.ding": "Stable",
      "zx.zhi": "Hold",
      "zx.po": "Break",
      "zx.wei": "Danger",
      "zx.cheng": "Complete",
      "zx.shou": "Collect",
      "zx.kai": "Open",
      "zx.bi": "Close",
      "jz.jiaZi": "JiaZi",
      "jz.yiChou": "YiChou",
      "jz.bingYin": "BingYin",
      "jz.dingMao": "DingMao",
      "jz.wuChen": "WuChen",
      "jz.jiSi": "JiSi",
      "jz.gengWu": "GengWu",
      "jz.xinWei": "XinWei",
      "jz.renShen": "RenShen",
      "jz.guiYou": "GuiYou",
      "jz.jiaXu": "JiaXu",
      "jz.yiHai": "YiHai",
      "jz.bingZi": "BingZi",
      "jz.dingChou": "DingChou",
      "jz.wuYin": "WuYin",
      "jz.jiMao": "JiMao",
      "jz.gengChen": "GengChen",
      "jz.xinSi": "XinSi",
      "jz.renWu": "RenWu",
      "jz.guiWei": "GuiWei",
      "jz.jiaShen": "JiaShen",
      "jz.yiYou": "YiYou",
      "jz.bingXu": "BingXu",
      "jz.dingHai": "DingHai",
      "jz.wuZi": "WuZi",
      "jz.jiChou": "JiChou",
      "jz.gengYin": "GengYin",
      "jz.xinMao": "XinMao",
      "jz.renChen": "RenChen",
      "jz.guiSi": "GuiSi",
      "jz.jiaWu": "JiaWu",
      "jz.yiWei": "YiWei",
      "jz.bingShen": "BingShen",
      "jz.dingYou": "DingYou",
      "jz.wuXu": "WuXu",
      "jz.jiHai": "JiHai",
      "jz.gengZi": "GengZi",
      "jz.xinChou": "XinChou",
      "jz.renYin": "RenYin",
      "jz.guiMao": "GuiMao",
      "jz.jiaChen": "JiaChen",
      "jz.yiSi": "YiSi",
      "jz.bingWu": "BingWu",
      "jz.dingWei": "DingWei",
      "jz.wuShen": "WuShen",
      "jz.jiYou": "JiYou",
      "jz.gengXu": "GengXu",
      "jz.xinHai": "XinHai",
      "jz.renZi": "RenZi",
      "jz.guiChou": "GuiChou",
      "jz.jiaYin": "JiaYin",
      "jz.yiMao": "YiMao",
      "jz.bingChen": "BingChen",
      "jz.dingSi": "DingSi",
      "jz.wuWu": "WuWu",
      "jz.jiWei": "JiWei",
      "jz.gengShen": "GengShen",
      "jz.xinYou": "XinYou",
      "jz.renXu": "RenXu",
      "jz.guiHai": "GuiHai",
      "sx.rat": "Rat",
      "sx.ox": "Ox",
      "sx.tiger": "Tiger",
      "sx.rabbit": "Rabbit",
      "sx.dragon": "Dragon",
      "sx.snake": "Snake",
      "sx.horse": "Horse",
      "sx.goat": "Goat",
      "sx.monkey": "Monkey",
      "sx.rooster": "Rooster",
      "sx.dog": "Dog",
      "sx.pig": "Pig",
      "dw.long": "Dragon",
      "dw.niu": "Ox",
      "dw.gou": "Dog",
      "dw.yang": "Goat",
      "dw.tu": "Rabbit",
      "dw.shu": "Rat",
      "dw.ji": "Rooster",
      "dw.ma": "Horse",
      "dw.hu": "Tiger",
      "dw.zhu": "Pig",
      "dw.hou": "Monkey",
      "dw.she": "Snake",
      "dw.huLi": "Fox",
      "dw.yan": "Swallow",
      "dw.bao": "Leopard",
      "dw.yuan": "Ape",
      "dw.yin": "Earthworm",
      "dw.lu": "Deer",
      "dw.wu": "Crow",
      "dw.lang": "Wolf",
      "dw.fu": "Bat",
      "wx.jin": "Metal",
      "wx.mu": "Wood",
      "wx.shui": "Water",
      "wx.huo": "Fire",
      "wx.tu": "Earth",
      "wx.ri": "Sun",
      "wx.yue": "Moon",
      "n.zero": "0",
      "n.one": "1",
      "n.two": "2",
      "n.three": "3",
      "n.four": "4",
      "n.five": "5",
      "n.six": "6",
      "n.seven": "7",
      "n.eight": "8",
      "n.nine": "9",
      "n.ten": "10",
      "n.eleven": "11",
      "n.twelve": "12",
      "w.sun": "Sunday",
      "w.mon": "Monday",
      "w.tues": "Tuesday",
      "w.wed": "Wednesday",
      "w.thur": "Thursday",
      "w.fri": "Friday",
      "w.sat": "Saturday",
      "xz.aries": "Aries",
      "xz.taurus": "Taurus",
      "xz.gemini": "Gemini",
      "xz.cancer": "Cancer",
      "xz.leo": "Leo",
      "xz.virgo": "Virgo",
      "xz.libra": "Libra",
      "xz.scorpio": "Scorpio",
      "xz.sagittarius": "Sagittarius",
      "xz.capricornus": "Capricornus",
      "xz.aquarius": "Aquarius",
      "xz.pisces": "Pisces",
      "bg.qian": "Qian",
      "bg.kun": "Kun",
      "bg.zhen": "Zhen",
      "bg.xun": "Xun",
      "bg.kan": "Kan",
      "bg.li": "Li",
      "bg.gen": "Gen",
      "bg.dui": "Dui",
      "ps.center": "Center",
      "ps.dong": "East",
      "ps.nan": "South",
      "ps.xi": "West",
      "ps.bei": "North",
      "ps.zhong": "Center",
      "ps.zhengDong": "East",
      "ps.zhengNan": "South",
      "ps.zhengXi": "West",
      "ps.zhengBei": "North",
      "ps.dongBei": "Northeast",
      "ps.dongNan": "Southeast",
      "ps.xiBei": "Northwest",
      "ps.xiNan": "Southwest",
      "jq.dongZhi": "Winter Solstice",
      "jq.xiaoHan": "Lesser Cold",
      "jq.daHan": "Great Cold",
      "jq.liChun": "Spring Beginning",
      "jq.yuShui": "Rain Water",
      "jq.jingZhe": "Awakening from Hibernation",
      "jq.chunFen": "Spring Equinox",
      "jq.qingMing": "Fresh Green",
      "jq.guYu": "Grain Rain",
      "jq.liXia": "Beginning of Summer",
      "jq.xiaoMan": "Lesser Fullness",
      "jq.mangZhong": "Grain in Ear",
      "jq.xiaZhi": "Summer Solstice",
      "jq.xiaoShu": "Lesser Heat",
      "jq.daShu": "Greater Heat",
      "jq.liQiu": "Beginning of Autumn",
      "jq.chuShu": "End of Heat",
      "jq.baiLu": "White Dew",
      "jq.qiuFen": "Autumnal Equinox",
      "jq.hanLu": "Cold Dew",
      "jq.shuangJiang": "First Frost",
      "jq.liDong": "Beginning of Winter",
      "jq.xiaoXue": "Light Snow",
      "jq.daXue": "Heavy Snow",
      "sn.qingLong": "Azure Dragon",
      "sn.baiHu": "White Tiger",
      "sn.zhuQue": "Rosefinch",
      "sn.xuanWu": "Black Tortoise",
      "sn.tianEn": "Serene Grace",
      "sn.siShen": "Death",
      "sn.tianMa": "Pegasus",
      "sn.baLong": "Eight Dragon",
      "sn.jiuHu": "Nine Tiger",
      "sn.qiNiao": "Seven Bird",
      "sn.liuShe": "Six Snake",
      "s.none": "None",
      "s.goodLuck": "Good luck",
      "s.badLuck": "Bad luck",
      "s.yin": "Yin",
      "s.yang": "Yang",
      "s.white": "White",
      "s.black": "Black",
      "s.blue": "Blue",
      "s.green": "Green",
      "s.yellow": "Yellow",
      "s.red": "Red",
      "s.purple": "Purple",
      "jr.chuXi": "Chinese New Year's Eve",
      "jr.chunJie": "Luna New Year",
      "jr.yuanXiao": "Lantern Festival",
      "jr.duanWu": "Dragon Boat Festival",
      "jr.qiXi": "Begging Festival",
      "jr.zhongQiu": "Mid-Autumn Festival",
      "jr.laBa": "Laba Festival",
      "jr.yuanDan": "New Year's Day",
      "jr.qingRen": "Valentine's Day",
      "jr.fuNv": "Women's Day",
      "jr.xiaoFei": "Consumer Rights Day",
      "jr.zhiShu": "Arbor Day",
      "jr.wuYi": "International Worker's Day",
      "jr.erTong": "Children's Day",
      "jr.qingNian": "Youth Day",
      "jr.yuRen": "April Fools' Day",
      "jr.jianDang": "Party's Day",
      "jr.jianJun": "Army Day",
      "jr.jiaoShi": "Teachers' Day",
      "jr.guoQing": "National Day",
      "jr.wanShengYe": "All Saints' Eve",
      "jr.wanSheng": "All Saints' Day",
      "jr.pingAn": "Christmas Eve",
      "jr.shengDan": "Christmas Day",
      "ts.zhan": "At",
      "ts.hu": "Household",
      "ts.zao": "Cooker",
      "ts.dui": "Pestle",
      "ts.xi": "Habitat",
      "ts.win": "Window",
      "ts.fang": "Room",
      "ts.chuang": "Bed",
      "ts.lu": "Stove",
      "ts.mo": "Mill",
      "ts.chu": "Kitchen",
      "ts.ce": "Toilet",
      "ts.cang": "Depot",
      "ts.cangKu": "Depot",
      "ts.daMen": "Gate",
      "ts.men": "Door",
      "ts.tang": "Hall",
      "ly.xianSheng": "Win first",
      "ly.xianFu": "Lose first",
      "ly.youYin": "Friend's referral",
      "ly.foMie": "Buddhism's demise",
      "ly.daAn": "Great safety",
      "ly.chiKou": "Chikagoro",
      "yj.jiSi": "Sacrifice",
      "yj.qiFu": "Pray",
      "yj.qiuSi": "Seek heirs",
      "yj.kaiGuang": "Consecretion",
      "yj.suHui": "Paint sculptural",
      "yj.qiJiao": "Build altar",
      "yj.zhaiJiao": "Taoist rites",
      "yj.muYu": "Bathing",
      "yj.chouShen": "Reward gods",
      "yj.zaoMiao": "Build temple",
      "yj.siZhao": "Offer kitchen god",
      "yj.fenXiang": "Burn incense",
      "yj.xieTu": "Earth gratitude",
      "yj.chuHuo": "Expel the flame",
      "yj.diaoKe": "Carving",
      "yj.jiaQu": "Marriage",
      "yj.DingHun": "Engagement",
      "yj.naCai": "Proposing",
      "yj.wenMing": "Ask name",
      "yj.naXu": "Uxorilocal marriage",
      "yj.guiNing": "Visit parents",
      "yj.anChuang": "Bed placing",
      "yj.heZhang": "Make up accounts",
      "yj.guanJi": "Crowning adulthood",
      "yj.dingMeng": "Make alliance",
      "yj.jinRenKou": "Adopt",
      "yj.caiYi": "Dressmaking",
      "yj.wanMian": "Cosmeticsurgery",
      "yj.kaiRong": "Open face",
      "yj.xiuFen": "Grave repair",
      "yj.qiZuan": "Open coffin",
      "yj.poTu": "Break earth",
      "yj.anZang": "Burial",
      "yj.liBei": "Tombstone erecting",
      "yj.chengFu": "Formation of clothes",
      "yj.chuFu": "Mourning clothes removal",
      "yj.kaiShengFen": "Open grave",
      "yj.heShouMu": "Make coffin",
      "yj.ruLian": "Body placing",
      "yj.yiJiu": "Move coffin",
      "yj.puDu": "Save soul",
      "yj.ruZhai": "Enter house",
      "yj.anXiang": "Incenst placement",
      "yj.anMen": "Door placing",
      "yj.xiuZao": "Repair",
      "yj.qiJi": "Digging",
      "yj.dongTu": "Break ground",
      "yj.shangLiang": "Beam placing",
      "yj.shuZhu": "Erecting pillars",
      "yj.kaiJing": "Open pond and well",
      "yj.zuoBei": "Make pond and fill water",
      "yj.chaiXie": "Smash house",
      "yj.poWu": "Break house",
      "yj.huaiYuan": "Demolish",
      "yj.buYuan": "Mending",
      "yj.faMuZuoLiang": "Make beams",
      "yj.zuoZhao": "Make stove",
      "yj.jieChu": "Removal",
      "yj.kaiZhuYan": "Build beam",
      "yj.chuanPing": "Build door",
      "yj.gaiWuHeJi": "Cover house",
      "yj.kaiCe": "Open toilet",
      "yj.zaoCang": "Build depot",
      "yj.saiXue": "Block nest",
      "yj.pingZhi": "Repair roads",
      "yj.zaoQiao": "Build bridge",
      "yj.zuoCe": "Build toilet",
      "yj.zhuDi": "Fill",
      "yj.kaiChi": "Open pond",
      "yj.faMu": "Lumbering",
      "yj.kaiQu": "Canalization",
      "yj.jueJing": "Dig well",
      "yj.saoShe": "Sweep house",
      "yj.fangShui": "Drainage",
      "yj.zaoWu": "Build house",
      "yj.heJi": "Close ridge",
      "yj.zaoChuChou": "Livestock thickening",
      "yj.xiuMen": "Repair door",
      "yj.dingSang": "Fix stone",
      "yj.zuoLiang": "Beam construction",
      "yj.xiuShi": "Decorate wall",
      "yj.jiaMa": "Erect horse",
      "yj.kaiShi": "Opening",
      "yj.guaBian": "Hang plaque",
      "yj.naChai": "Accept wealth",
      "yj.qiuCai": "Seek wealth",
      "yj.kaiCang": "Open depot",
      "yj.maiChe": "Buy car",
      "yj.zhiChan": "Buy property",
      "yj.guYong": "Hire",
      "yj.chuHuoCai": "Delivery",
      "yj.anJiXie": "Build machine",
      "yj.zaoCheQi": "Build car",
      "yj.jingLuo": "Build loom",
      "yj.yunNiang": "Brew",
      "yj.zuoRan": "Dye",
      "yj.guZhu": "Cast",
      "yj.zaoChuan": "Build boat",
      "yj.geMi": "Harvest honey",
      "yj.zaiZhong": "Farming",
      "yj.quYu": "Fishing",
      "yj.jieWang": "Netting",
      "yj.muYang": "Graze",
      "yj.anDuiWei": "Build rub",
      "yj.xiYi": "Learn",
      "yj.ruXue": "Enter school",
      "yj.liFa": "Haircut",
      "yj.tanBing": "Visiting",
      "yj.jianGui": "Meet noble",
      "yj.chengChuan": "Ride boat",
      "yj.duShui": "Cross water",
      "yj.zhenJiu": "Acupuncture",
      "yj.chuXing": "Travel",
      "yj.yiXi": "Move",
      "yj.fenJu": "Live apart",
      "yj.TiTou": "Shave",
      "yj.zhengShou": "Manicure",
      "yj.naChu": "Feed livestock",
      "yj.buZhuo": "Catch",
      "yj.tianLie": "Hunt",
      "yj.jiaoNiuMa": "Train horse",
      "yj.huiQinYou": "Meet friends",
      "yj.fuRen": "Go post",
      "yj.qiuYi": "See doctor",
      "yj.zhiBing": "Treat",
      "yj.ciSong": "Litigation",
      "yj.qiJiDongTu": "Lay foundation",
      "yj.poWuHuaiYuan": "Demolish",
      "yj.gaiWu": "Build house",
      "yj.zaoCangKu": "Build depot",
      "yj.liQuanJiaoYi": "Covenant trade",
      "yj.jiaoYi": "Trade",
      "yj.liQuan": "Covenant",
      "yj.anJi": "Install machine",
      "yj.huiYou": "Meet friends",
      "yj.qiuYiLiaoBing": "Seek treatment",
      "yj.zhuShi": "Everything Sucks",
      "yj.yuShi": "Do nothing else",
      "yj.xingSang": "Funeral",
      "yj.duanYi": "Block ant hole",
      "yj.guiXiu": "Place beam",
      "xx.bi": "Finish",
      "xx.yi": "Wing",
      "xx.ji": "Sieve",
      "xx.kui": "Qui",
      "xx.gui": "Ghost",
      "xx.di": "Foundation",
      "xx.xu": "Virtual",
      "xx.wei": "Danger",
      "xx.zi": "Mouth",
      "xx.zhen": "Cross-bar",
      "xx.dou": "Fight",
      "xx.lou": "Weak",
      "xx.liu": "Willow",
      "xx.fang": "House",
      "xx.xin": "Heart",
      "xx.shi": "Room",
      "xx.can": "Join",
      "xx.jiao": "Horn",
      "xx.niu": "Ox",
      "xx.vei": "Stomach",
      "xx.xing": "Star",
      "xx.zhang": "Chang",
      "xx.tail": "Tail",
      "xx.qiang": "Wall",
      "xx.jing": "Well",
      "xx.kang": "Kang",
      "xx.nv": "Female",
      "xx.mao": "Mao",
      "sz.chun": "Spring",
      "sz.xia": "Summer",
      "sz.qiu": "Autumn",
      "sz.dong": "Winter",
      "yx.shuo": "New",
      "yx.eMeiXin": "New waxing",
      "yx.eMei": "Waxing",
      "yx.xi": "Evening",
      "yx.shangXian": "First quarter",
      "yx.jiuYe": "Nine night",
      "yx.night": "Night",
      "yx.jianYingTu": "Gibbous",
      "yx.xiaoWang": "Little full",
      "yx.wang": "Full",
      "yx.jianKuiTu": "Disseminating",
      "yx.xiaXian": "Third quarter",
      "yx.eMeiCan": "Waning waxing",
      "yx.can": "Waning",
      "yx.xiao": "Daybreak",
      "yx.hui": "Obscure",
      "ny.sangZhe": "Cudrania",
      "ny.baiLa": "Wax",
      "ny.yangLiu": "Willow",
      "ny.jinBo": "Foil",
      "ny.haiZhong": "Sea",
      "ny.daHai": "Ocean",
      "ny.shaZhong": "Sand",
      "ny.luZhong": "Stove",
      "ny.shanXia": "Piedmont",
      "ny.daLin": "Forest",
      "ny.pingDi": "Land",
      "ny.luPang": "Roadside",
      "ny.biShang": "Wall",
      "ny.jianFeng": "Blade",
      "ny.shanTou": "Hilltop",
      "ny.fuDeng": "Light",
      "ny.jianXia": "Valleyn",
      "ny.tianHe": "River",
      "ny.chengTou": "City",
      "ny.daYi": "Post",
      "ny.chaiChuan": "Ornaments",
      "ny.quanZhong": "Spring",
      "ny.daXi": "Stream",
      "ny.wuShang": "Roof",
      "ny.piLi": "Thunderbolt",
      "ny.tianShang": "Sky",
      "ny.songBo": "Coniferin",
      "ny.shiLiu": "Pomegranate",
      "ny.changLiu": "Flows"
    }
  };
  I18n._OBJ_STRING = {
    "LunarUtil": {
      "TIAN_SHEN_TYPE": LunarUtil.TIAN_SHEN_TYPE,
      "TIAN_SHEN_TYPE_LUCK": LunarUtil.TIAN_SHEN_TYPE_LUCK,
      "XIU_LUCK": LunarUtil.XIU_LUCK,
      "LU": LunarUtil.LU,
      "XIU": LunarUtil.XIU,
      "SHA": LunarUtil.SHA,
      "POSITION_DESC": LunarUtil.POSITION_DESC,
      "NAYIN": LunarUtil.NAYIN,
      "WU_XING_GAN": LunarUtil.WU_XING_GAN,
      "WU_XING_ZHI": LunarUtil.WU_XING_ZHI,
      "SHOU": LunarUtil.SHOU,
      "GONG": LunarUtil.GONG,
      "FESTIVAL": LunarUtil.FESTIVAL,
      "ZHENG": LunarUtil.ZHENG,
      "ANIMAL": LunarUtil.ANIMAL,
      "SHI_SHEN": LunarUtil.SHI_SHEN,
      "XIU_SONG": LunarUtil.XIU_SONG
    },
    "SolarUtil": {
      "FESTIVAL": SolarUtil.FESTIVAL
    },
    "TaoUtil": {
      "BA_HUI": TaoUtil.BA_HUI,
      "BA_JIE": TaoUtil.BA_JIE
    }
  };
  I18n._DICT_STRING = {
    "LunarUtil": {
      "TIAN_SHEN_TYPE": {},
      "TIAN_SHEN_TYPE_LUCK": {},
      "XIU_LUCK": {},
      "LU": {},
      "XIU": {},
      "SHA": {},
      "POSITION_DESC": {},
      "NAYIN": {},
      "WU_XING_GAN": {},
      "WU_XING_ZHI": {},
      "SHOU": {},
      "GONG": {},
      "FESTIVAL": {},
      "ZHENG": {},
      "ANIMAL": {},
      "SHI_SHEN": {},
      "XIU_SONG": {}
    },
    "SolarUtil": {
      "FESTIVAL": {}
    },
    "TaoUtil": {
      "BA_HUI": {},
      "BA_JIE": {}
    }
  };
  I18n._DICT_NUMBER = {
    "LunarUtil": {
      "ZHI_TIAN_SHEN_OFFSET": {},
      "CHANG_SHENG_OFFSET": {}
    }
  };
  I18n._OBJ_NUMBER = {
    "LunarUtil": {
      "ZHI_TIAN_SHEN_OFFSET": LunarUtil.ZHI_TIAN_SHEN_OFFSET,
      "CHANG_SHENG_OFFSET": LunarUtil.CHANG_SHENG_OFFSET
    }
  };
  I18n._DICT_ARRAY = {
    "LunarUtil": {
      "ZHI_HIDE_GAN": {}
    }
  };
  I18n._OBJ_ARRAY = {
    "LunarUtil": {
      "ZHI_HIDE_GAN": LunarUtil.ZHI_HIDE_GAN
    }
  };
  I18n._ARRAYS = {
    "LunarUtil": {
      "GAN": [],
      "ZHI": [],
      "JIA_ZI": [],
      "ZHI_XING": [],
      "XUN": [],
      "XUN_KONG": [],
      "CHONG": [],
      "CHONG_GAN": [],
      "CHONG_GAN_TIE": [],
      "HE_GAN_5": [],
      "HE_ZHI_6": [],
      "SHENGXIAO": [],
      "NUMBER": [],
      "POSITION_XI": [],
      "POSITION_YANG_GUI": [],
      "POSITION_YIN_GUI": [],
      "POSITION_FU": [],
      "POSITION_FU_2": [],
      "POSITION_CAI": [],
      "POSITION_TAI_SUI_YEAR": [],
      "POSITION_GAN": [],
      "POSITION_ZHI": [],
      "JIE_QI": [],
      "JIE_QI_IN_USE": [],
      "TIAN_SHEN": [],
      "SHEN_SHA": [],
      "PENGZU_GAN": [],
      "PENGZU_ZHI": [],
      "MONTH_ZHI": [],
      "CHANG_SHENG": [],
      "HOU": [],
      "WU_HOU": [],
      "POSITION_TAI_DAY": [],
      "POSITION_TAI_MONTH": [],
      "YI_JI": [],
      "LIU_YAO": [],
      "MONTH": [],
      "SEASON": [],
      "DAY": [],
      "YUE_XIANG": []
    },
    "SolarUtil": {
      "WEEK": [],
      "XINGZUO": []
    },
    "TaoUtil": {
      "AN_WU": []
    },
    "FotoUtil": {
      "XIU_27": []
    },
    "NineStarUtil": {
      "NUMBER": [],
      "WU_XING": [],
      "POSITION": [],
      "LUCK_XUAN_KONG": [],
      "YIN_YANG_QI_MEN": [],
      "COLOR": []
    }
  };
  I18n._OBJ_ARRAYS = {
    "LunarUtil": {
      "GAN": LunarUtil.GAN,
      "ZHI": LunarUtil.ZHI,
      "JIA_ZI": LunarUtil.JIA_ZI,
      "ZHI_XING": LunarUtil.ZHI_XING,
      "XUN": LunarUtil.XUN,
      "XUN_KONG": LunarUtil.XUN_KONG,
      "CHONG": LunarUtil.CHONG,
      "CHONG_GAN": LunarUtil.CHONG_GAN,
      "CHONG_GAN_TIE": LunarUtil.CHONG_GAN_TIE,
      "HE_GAN_5": LunarUtil.HE_GAN_5,
      "HE_ZHI_6": LunarUtil.HE_ZHI_6,
      "SHENGXIAO": LunarUtil.SHENGXIAO,
      "NUMBER": LunarUtil.NUMBER,
      "POSITION_XI": LunarUtil.POSITION_XI,
      "POSITION_YANG_GUI": LunarUtil.POSITION_YANG_GUI,
      "POSITION_YIN_GUI": LunarUtil.POSITION_YIN_GUI,
      "POSITION_FU": LunarUtil.POSITION_FU,
      "POSITION_FU_2": LunarUtil.POSITION_FU_2,
      "POSITION_CAI": LunarUtil.POSITION_CAI,
      "POSITION_TAI_SUI_YEAR": LunarUtil.POSITION_TAI_SUI_YEAR,
      "POSITION_GAN": LunarUtil.POSITION_GAN,
      "POSITION_ZHI": LunarUtil.POSITION_ZHI,
      "JIE_QI": LunarUtil.JIE_QI,
      "JIE_QI_IN_USE": LunarUtil.JIE_QI_IN_USE,
      "TIAN_SHEN": LunarUtil.TIAN_SHEN,
      "SHEN_SHA": LunarUtil.SHEN_SHA,
      "PENGZU_GAN": LunarUtil.PENGZU_GAN,
      "PENGZU_ZHI": LunarUtil.PENGZU_ZHI,
      "MONTH_ZHI": LunarUtil.MONTH_ZHI,
      "CHANG_SHENG": LunarUtil.CHANG_SHENG,
      "HOU": LunarUtil.HOU,
      "WU_HOU": LunarUtil.WU_HOU,
      "POSITION_TAI_DAY": LunarUtil.POSITION_TAI_DAY,
      "POSITION_TAI_MONTH": LunarUtil.POSITION_TAI_MONTH,
      "YI_JI": LunarUtil.YI_JI,
      "LIU_YAO": LunarUtil.LIU_YAO,
      "MONTH": LunarUtil.MONTH,
      "SEASON": LunarUtil.SEASON,
      "DAY": LunarUtil.DAY,
      "YUE_XIANG": LunarUtil.YUE_XIANG
    },
    "SolarUtil": {
      "WEEK": SolarUtil.WEEK,
      "XINGZUO": SolarUtil.XINGZUO
    },
    "TaoUtil": {
      "AN_WU": TaoUtil.AN_WU
    },
    "FotoUtil": {
      "XIU_27": FotoUtil.XIU_27
    },
    "NineStarUtil": {
      "NUMBER": NineStarUtil.NUMBER,
      "WU_XING": NineStarUtil.WU_XING,
      "POSITION": NineStarUtil.POSITION,
      "LUCK_XUAN_KONG": NineStarUtil.LUCK_XUAN_KONG,
      "YIN_YANG_QI_MEN": NineStarUtil.YIN_YANG_QI_MEN,
      "COLOR": NineStarUtil.COLOR
    }
  };
  var LiuNian = class {
    constructor(daYun, index) {
      this._year = daYun.getStartYear() + index;
      this._age = daYun.getStartAge() + index;
      this._index = index;
      this._daYun = daYun;
      this._lunar = daYun.getLunar();
    }
    getYear() {
      return this._year;
    }
    getAge() {
      return this._age;
    }
    getIndex() {
      return this._index;
    }
    getLunar() {
      return this._lunar;
    }
    getGanZhi() {
      let offset = LunarUtil.getJiaZiIndex(this._lunar.getJieQiTable()[I18n.getMessage("jq.liChun")].getLunar().getYearInGanZhiExact()) + this._index;
      if (this._daYun.getIndex() > 0) {
        offset += this._daYun.getStartAge() - 1;
      }
      offset %= LunarUtil.JIA_ZI.length;
      return LunarUtil.JIA_ZI[offset];
    }
    getXun() {
      return LunarUtil.getXun(this.getGanZhi());
    }
    getXunKong() {
      return LunarUtil.getXunKong(this.getGanZhi());
    }
    getLiuYue() {
      const l = [];
      for (let i = 0; i < 12; i++) {
        l.push(new LiuYue(this, i));
      }
      return l;
    }
  };
  var XiaoYun = class {
    constructor(daYun, index, forward) {
      this._year = daYun.getStartYear() + index;
      this._age = daYun.getStartAge() + index;
      this._index = index;
      this._daYun = daYun;
      this._lunar = daYun.getLunar();
      this._forward = forward;
    }
    getYear() {
      return this._year;
    }
    getAge() {
      return this._age;
    }
    getIndex() {
      return this._index;
    }
    getGanZhi() {
      let offset = LunarUtil.getJiaZiIndex(this._lunar.getTimeInGanZhi());
      let add = this._index + 1;
      if (this._daYun.getIndex() > 0) {
        add += this._daYun.getStartAge() - 1;
      }
      offset += this._forward ? add : -add;
      const size = LunarUtil.JIA_ZI.length;
      while (offset < 0) {
        offset += size;
      }
      offset %= size;
      return LunarUtil.JIA_ZI[offset];
    }
    getXun() {
      return LunarUtil.getXun(this.getGanZhi());
    }
    getXunKong() {
      return LunarUtil.getXunKong(this.getGanZhi());
    }
  };
  var DaYun = class {
    constructor(yun, index) {
      const lunar = yun.getLunar();
      const birthYear = lunar.getSolar().getYear();
      const year = yun.getStartSolar().getYear();
      let startYear = birthYear;
      let startAge = 1;
      let endYear = year - 1;
      let endAge = year - birthYear;
      if (index >= 1) {
        startYear = year + (index - 1) * 10;
        startAge = startYear - birthYear + 1;
        endYear = startYear + 9;
        endAge = startAge + 9;
      }
      this._startYear = startYear;
      this._endYear = endYear;
      this._startAge = startAge;
      this._endAge = endAge;
      this._index = index;
      this._yun = yun;
      this._lunar = lunar;
    }
    getStartYear() {
      return this._startYear;
    }
    getEndYear() {
      return this._endYear;
    }
    getStartAge() {
      return this._startAge;
    }
    getEndAge() {
      return this._endAge;
    }
    getIndex() {
      return this._index;
    }
    getLunar() {
      return this._lunar;
    }
    getGanZhi() {
      if (this._index < 1) {
        return "";
      }
      let offset = LunarUtil.getJiaZiIndex(this._lunar.getMonthInGanZhiExact());
      offset += this._yun.isForward() ? this._index : -this._index;
      const size = LunarUtil.JIA_ZI.length;
      if (offset >= size) {
        offset -= size;
      }
      if (offset < 0) {
        offset += size;
      }
      return LunarUtil.JIA_ZI[offset];
    }
    getXun() {
      return LunarUtil.getXun(this.getGanZhi());
    }
    getXunKong() {
      return LunarUtil.getXunKong(this.getGanZhi());
    }
    getLiuNian(n = 10) {
      if (this._index < 1) {
        n = this._endYear - this._startYear + 1;
      }
      const l = [];
      for (let i = 0; i < n; i++) {
        l.push(new LiuNian(this, i));
      }
      return l;
    }
    getXiaoYun(n = 10) {
      if (this._index < 1) {
        n = this._endYear - this._startYear + 1;
      }
      const l = [];
      for (let i = 0; i < n; i++) {
        l.push(new XiaoYun(this, i, this._yun.isForward()));
      }
      return l;
    }
  };
  var Yun = class {
    constructor(lunar, gender, sect = 1) {
      this._gender = gender;
      this._lunar = lunar;
      const yang = 0 === lunar.getYearGanIndexExact() % 2;
      const man = 1 === gender;
      const forward = yang && man || !yang && !man;
      this._forward = forward;
      const prev = lunar.getPrevJie();
      const next = lunar.getNextJie();
      const current = lunar.getSolar();
      const start = forward ? current : prev.getSolar();
      const end = forward ? next.getSolar() : current;
      let hour = 0;
      if (2 === sect) {
        let minutes = end.subtractMinute(start);
        const year = Math.floor(minutes / 4320);
        minutes -= year * 4320;
        const month = Math.floor(minutes / 360);
        minutes -= month * 360;
        const day = Math.floor(minutes / 12);
        minutes -= day * 12;
        hour = minutes * 2;
        this._startYear = year;
        this._startMonth = month;
        this._startDay = day;
      } else {
        const endTimeZhiIndex = end.getHour() == 23 ? 11 : LunarUtil.getTimeZhiIndex(end.toYmdHms().substring(11, 16));
        const startTimeZhiIndex = start.getHour() == 23 ? 11 : LunarUtil.getTimeZhiIndex(start.toYmdHms().substring(11, 16));
        let hourDiff = endTimeZhiIndex - startTimeZhiIndex;
        let dayDiff = end.subtract(start);
        if (hourDiff < 0) {
          hourDiff += 12;
          dayDiff--;
        }
        const monthDiff = Math.floor(hourDiff * 10 / 30);
        const month = dayDiff * 4 + monthDiff;
        this._startDay = hourDiff * 10 - monthDiff * 30;
        const year = Math.floor(month / 12);
        this._startMonth = month - year * 12;
        this._startYear = year;
      }
      this._startHour = hour;
    }
    getGender() {
      return this._gender;
    }
    getStartYear() {
      return this._startYear;
    }
    getStartMonth() {
      return this._startMonth;
    }
    getStartDay() {
      return this._startDay;
    }
    getStartHour() {
      return this._startHour;
    }
    isForward() {
      return this._forward;
    }
    getLunar() {
      return this._lunar;
    }
    getStartSolar() {
      let solar = this._lunar.getSolar();
      solar = solar.nextYear(this._startYear);
      solar = solar.nextMonth(this._startMonth);
      solar = solar.next(this._startDay);
      return solar.nextHour(this._startHour);
    }
    getDaYun(n = 10) {
      const l = [];
      for (let i = 0; i < n; i++) {
        l.push(new DaYun(this, i));
      }
      return l;
    }
  };
  var EightChar = class _EightChar {
    constructor(lunar) {
      this._sect = 2;
      this._lunar = lunar;
    }
    static fromLunar(lunar) {
      return new _EightChar(lunar);
    }
    getSect() {
      return this._sect;
    }
    setSect(sect) {
      this._sect = 1 == sect ? 1 : 2;
    }
    getDayGanIndex() {
      return 2 === this._sect ? this._lunar.getDayGanIndexExact2() : this._lunar.getDayGanIndexExact();
    }
    getDayZhiIndex() {
      return 2 === this._sect ? this._lunar.getDayZhiIndexExact2() : this._lunar.getDayZhiIndexExact();
    }
    getYear() {
      return this._lunar.getYearInGanZhiExact();
    }
    getYearGan() {
      return this._lunar.getYearGanExact();
    }
    getYearZhi() {
      return this._lunar.getYearZhiExact();
    }
    getYearHideGan() {
      const v = LunarUtil.ZHI_HIDE_GAN[this.getYearZhi()];
      return v ? v : [];
    }
    getYearWuXing() {
      const gan = LunarUtil.WU_XING_GAN[this.getYearGan()];
      const zhi = LunarUtil.WU_XING_ZHI[this.getYearZhi()];
      return gan && zhi ? gan + zhi : "";
    }
    getYearNaYin() {
      const v = LunarUtil.NAYIN[this.getYear()];
      return v ? v : "";
    }
    getYearShiShenGan() {
      const v = LunarUtil.SHI_SHEN[this.getDayGan() + this.getYearGan()];
      return v ? v : "";
    }
    getYearShiShenZhi() {
      const dayGan = this.getDayGan();
      const hideGan = LunarUtil.ZHI_HIDE_GAN[this.getYearZhi()];
      const l = [];
      if (hideGan) {
        for (let i = 0, j = hideGan.length; i < j; i++) {
          const v = LunarUtil.SHI_SHEN[dayGan + hideGan[i]];
          if (v) {
            l.push(v);
          }
        }
      }
      return l;
    }
    getDiShi(zhiIndex) {
      const offset = LunarUtil.CHANG_SHENG_OFFSET[this.getDayGan()];
      if (offset == void 0) {
        return "";
      }
      let index = offset + (this.getDayGanIndex() % 2 == 0 ? zhiIndex : -zhiIndex);
      if (index >= 12) {
        index -= 12;
      }
      if (index < 0) {
        index += 12;
      }
      return LunarUtil.CHANG_SHENG[index];
    }
    getYearDiShi() {
      return this.getDiShi(this._lunar.getYearZhiIndexExact());
    }
    getYearXun() {
      return this._lunar.getYearXunExact();
    }
    getYearXunKong() {
      return this._lunar.getYearXunKongExact();
    }
    getMonth() {
      return this._lunar.getMonthInGanZhiExact();
    }
    getMonthGan() {
      return this._lunar.getMonthGanExact();
    }
    getMonthZhi() {
      return this._lunar.getMonthZhiExact();
    }
    getMonthHideGan() {
      const v = LunarUtil.ZHI_HIDE_GAN[this.getMonthZhi()];
      return v ? v : [];
    }
    getMonthWuXing() {
      const gan = LunarUtil.WU_XING_GAN[this.getMonthGan()];
      const zhi = LunarUtil.WU_XING_ZHI[this.getMonthZhi()];
      return gan && zhi ? gan + zhi : "";
    }
    getMonthNaYin() {
      const v = LunarUtil.NAYIN[this.getMonth()];
      return v ? v : "";
    }
    getMonthShiShenGan() {
      const v = LunarUtil.SHI_SHEN[this.getDayGan() + this.getMonthGan()];
      return v ? v : "";
    }
    getMonthShiShenZhi() {
      const dayGan = this.getDayGan();
      const hideGan = LunarUtil.ZHI_HIDE_GAN[this.getMonthZhi()];
      const l = [];
      if (hideGan) {
        for (let i = 0, j = hideGan.length; i < j; i++) {
          const v = LunarUtil.SHI_SHEN[dayGan + hideGan[i]];
          if (v) {
            l.push(v);
          }
        }
      }
      return l;
    }
    getMonthDiShi() {
      return this.getDiShi(this._lunar.getMonthZhiIndexExact());
    }
    getMonthXun() {
      return this._lunar.getMonthXunExact();
    }
    getMonthXunKong() {
      return this._lunar.getMonthXunKongExact();
    }
    getDay() {
      return 2 === this._sect ? this._lunar.getDayInGanZhiExact2() : this._lunar.getDayInGanZhiExact();
    }
    getDayGan() {
      return 2 === this._sect ? this._lunar.getDayGanExact2() : this._lunar.getDayGanExact();
    }
    getDayZhi() {
      return 2 === this._sect ? this._lunar.getDayZhiExact2() : this._lunar.getDayZhiExact();
    }
    getDayHideGan() {
      const v = LunarUtil.ZHI_HIDE_GAN[this.getDayZhi()];
      return v ? v : [];
    }
    getDayWuXing() {
      const gan = LunarUtil.WU_XING_GAN[this.getDayGan()];
      const zhi = LunarUtil.WU_XING_ZHI[this.getDayZhi()];
      return gan && zhi ? gan + zhi : "";
    }
    getDayNaYin() {
      const v = LunarUtil.NAYIN[this.getDay()];
      return v ? v : "";
    }
    getDayShiShenGan() {
      return "\u65E5\u4E3B";
    }
    getDayShiShenZhi() {
      const dayGan = this.getDayGan();
      const hideGan = LunarUtil.ZHI_HIDE_GAN[this.getDayZhi()];
      const l = [];
      if (hideGan) {
        for (let i = 0, j = hideGan.length; i < j; i++) {
          const v = LunarUtil.SHI_SHEN[dayGan + hideGan[i]];
          if (v) {
            l.push(v);
          }
        }
      }
      return l;
    }
    getDayDiShi() {
      return this.getDiShi(this.getDayZhiIndex());
    }
    getDayXun() {
      return 2 === this._sect ? this._lunar.getDayXunExact2() : this._lunar.getDayXunExact();
    }
    getDayXunKong() {
      return 2 === this._sect ? this._lunar.getDayXunKongExact2() : this._lunar.getDayXunKongExact();
    }
    getTime() {
      return this._lunar.getTimeInGanZhi();
    }
    getTimeGan() {
      return this._lunar.getTimeGan();
    }
    getTimeZhi() {
      return this._lunar.getTimeZhi();
    }
    getTimeHideGan() {
      const v = LunarUtil.ZHI_HIDE_GAN[this.getTimeZhi()];
      return v ? v : [];
    }
    getTimeWuXing() {
      const gan = LunarUtil.WU_XING_GAN[this._lunar.getTimeGan()];
      const zhi = LunarUtil.WU_XING_ZHI[this._lunar.getTimeZhi()];
      return gan && zhi ? gan + zhi : "";
    }
    getTimeNaYin() {
      const v = LunarUtil.NAYIN[this.getTime()];
      return v ? v : "";
    }
    getTimeShiShenGan() {
      const v = LunarUtil.SHI_SHEN[this.getDayGan() + this.getTimeGan()];
      return v ? v : "";
    }
    getTimeShiShenZhi() {
      const dayGan = this.getDayGan();
      const hideGan = LunarUtil.ZHI_HIDE_GAN[this.getTimeZhi()];
      const l = [];
      if (hideGan) {
        for (let i = 0, j = hideGan.length; i < j; i++) {
          const v = LunarUtil.SHI_SHEN[dayGan + hideGan[i]];
          if (v) {
            l.push(v);
          }
        }
      }
      return l;
    }
    getTimeDiShi() {
      return this.getDiShi(this._lunar.getTimeZhiIndex());
    }
    getTimeXun() {
      return this._lunar.getTimeXun();
    }
    getTimeXunKong() {
      return this._lunar.getTimeXunKong();
    }
    getTaiYuan() {
      let ganIndex = this._lunar.getMonthGanIndexExact() + 1;
      if (ganIndex >= 10) {
        ganIndex -= 10;
      }
      let zhiIndex = this._lunar.getMonthZhiIndexExact() + 3;
      if (zhiIndex >= 12) {
        zhiIndex -= 12;
      }
      return LunarUtil.GAN[ganIndex + 1] + LunarUtil.ZHI[zhiIndex + 1];
    }
    getTaiYuanNaYin() {
      const v = LunarUtil.NAYIN[this.getTaiYuan()];
      return v ? v : "";
    }
    getTaiXi() {
      const ganIndex = 2 == this._sect ? this._lunar.getDayGanIndexExact2() : this._lunar.getDayGanIndexExact();
      const zhiIndex = 2 == this._sect ? this._lunar.getDayZhiIndexExact2() : this._lunar.getDayZhiIndexExact();
      return LunarUtil.HE_GAN_5[ganIndex] + LunarUtil.HE_ZHI_6[zhiIndex];
    }
    getTaiXiNaYin() {
      const v = LunarUtil.NAYIN[this.getTaiXi()];
      return v ? v : "";
    }
    getMingGong() {
      const monthZhiIndex = LunarUtil.find(this.getMonthZhi(), LunarUtil.MONTH_ZHI).index;
      const timeZhiIndex = LunarUtil.find(this.getTimeZhi(), LunarUtil.MONTH_ZHI).index;
      let offset = monthZhiIndex + timeZhiIndex;
      offset = (offset >= 14 ? 26 : 14) - offset;
      let ganIndex = (this._lunar.getYearGanIndexExact() + 1) * 2 + offset;
      while (ganIndex > 10) {
        ganIndex -= 10;
      }
      return LunarUtil.GAN[ganIndex] + LunarUtil.MONTH_ZHI[offset];
    }
    getMingGongNaYin() {
      const v = LunarUtil.NAYIN[this.getMingGong()];
      return v ? v : "";
    }
    getShenGong() {
      const monthZhiIndex = LunarUtil.find(this.getMonthZhi(), LunarUtil.MONTH_ZHI).index;
      const timeZhiIndex = LunarUtil.find(this.getTimeZhi(), LunarUtil.ZHI).index;
      let offset = monthZhiIndex + timeZhiIndex;
      if (offset > 12) {
        offset -= 12;
      }
      let ganIndex = (this._lunar.getYearGanIndexExact() + 1) * 2 + offset;
      while (ganIndex > 10) {
        ganIndex -= 10;
      }
      return LunarUtil.GAN[ganIndex] + LunarUtil.MONTH_ZHI[offset];
    }
    getShenGongNaYin() {
      const v = LunarUtil.NAYIN[this.getShenGong()];
      return v ? v : "";
    }
    getLunar() {
      return this._lunar;
    }
    getYun(gender, sect = 1) {
      return new Yun(this._lunar, gender, sect);
    }
    toString() {
      return this.getYear() + " " + this.getMonth() + " " + this.getDay() + " " + this.getTime();
    }
  };
  var _NineStar = class {
    static fromIndex(index) {
      return new _NineStar(index);
    }
    constructor(index) {
      this._index = index;
    }
    getNumber() {
      return NineStarUtil.NUMBER[this._index];
    }
    getColor() {
      return NineStarUtil.COLOR[this._index];
    }
    getWuXing() {
      return NineStarUtil.WU_XING[this._index];
    }
    getPosition() {
      return NineStarUtil.POSITION[this._index];
    }
    getPositionDesc() {
      const v = LunarUtil.POSITION_DESC[this.getPosition()];
      return v ? v : "";
    }
    getNameInXuanKong() {
      return _NineStar.NAME_XUAN_KONG[this._index];
    }
    getNameInBeiDou() {
      return _NineStar.NAME_BEI_DOU[this._index];
    }
    getNameInQiMen() {
      return _NineStar.NAME_QI_MEN[this._index];
    }
    getNameInTaiYi() {
      return _NineStar.NAME_TAI_YI[this._index];
    }
    getLuckInQiMen() {
      return _NineStar.LUCK_QI_MEN[this._index];
    }
    getLuckInXuanKong() {
      return NineStarUtil.LUCK_XUAN_KONG[this._index];
    }
    getYinYangInQiMen() {
      return NineStarUtil.YIN_YANG_QI_MEN[this._index];
    }
    getTypeInTaiYi() {
      return _NineStar.TYPE_TAI_YI[this._index];
    }
    getBaMenInQiMen() {
      return _NineStar.BA_MEN_QI_MEN[this._index];
    }
    getSongInTaiYi() {
      return _NineStar.SONG_TAI_YI[this._index];
    }
    getIndex() {
      return this._index;
    }
    toString() {
      return this.getNumber() + this.getColor() + this.getWuXing() + this.getNameInBeiDou();
    }
    toFullString() {
      let s = this.getNumber();
      s += this.getColor();
      s += this.getWuXing();
      s += " ";
      s += this.getPosition();
      s += "(";
      s += this.getPositionDesc();
      s += ") ";
      s += this.getNameInBeiDou();
      s += " \u7384\u7A7A[";
      s += this.getNameInXuanKong();
      s += " ";
      s += this.getLuckInXuanKong();
      s += "] \u5947\u95E8[";
      s += this.getNameInQiMen();
      s += " ";
      s += this.getLuckInQiMen();
      if (this.getBaMenInQiMen().length > 0) {
        s += " ";
        s += this.getBaMenInQiMen();
        s += "\u95E8";
      }
      s += " ";
      s += this.getYinYangInQiMen();
      s += "] \u592A\u4E59[";
      s += this.getNameInTaiYi();
      s += " ";
      s += this.getTypeInTaiYi();
      s += "]";
      return s;
    }
  };
  var NineStar = _NineStar;
  NineStar.NAME_BEI_DOU = ["\u5929\u67A2", "\u5929\u7487", "\u5929\u7391", "\u5929\u6743", "\u7389\u8861", "\u5F00\u9633", "\u6447\u5149", "\u6D1E\u660E", "\u9690\u5143"];
  NineStar.NAME_XUAN_KONG = ["\u8D2A\u72FC", "\u5DE8\u95E8", "\u7984\u5B58", "\u6587\u66F2", "\u5EC9\u8D1E", "\u6B66\u66F2", "\u7834\u519B", "\u5DE6\u8F85", "\u53F3\u5F3C"];
  NineStar.NAME_QI_MEN = ["\u5929\u84EC", "\u5929\u82AE", "\u5929\u51B2", "\u5929\u8F85", "\u5929\u79BD", "\u5929\u5FC3", "\u5929\u67F1", "\u5929\u4EFB", "\u5929\u82F1"];
  NineStar.BA_MEN_QI_MEN = ["\u4F11", "\u6B7B", "\u4F24", "\u675C", "", "\u5F00", "\u60CA", "\u751F", "\u666F"];
  NineStar.NAME_TAI_YI = ["\u592A\u4E59", "\u6444\u63D0", "\u8F69\u8F95", "\u62DB\u6447", "\u5929\u7B26", "\u9752\u9F99", "\u54B8\u6C60", "\u592A\u9634", "\u5929\u4E59"];
  NineStar.TYPE_TAI_YI = ["\u5409\u795E", "\u51F6\u795E", "\u5B89\u795E", "\u5B89\u795E", "\u51F6\u795E", "\u5409\u795E", "\u51F6\u795E", "\u5409\u795E", "\u5409\u795E"];
  NineStar.SONG_TAI_YI = ["\u95E8\u4E2D\u592A\u4E59\u660E\uFF0C\u661F\u5B98\u53F7\u8D2A\u72FC\uFF0C\u8D4C\u5F69\u8D22\u559C\u65FA\uFF0C\u5A5A\u59FB\u5927\u5409\u660C\uFF0C\u51FA\u5165\u65E0\u963B\u6321\uFF0C\u53C2\u8C12\u89C1\u8D24\u826F\uFF0C\u6B64\u884C\u4E09\u4E94\u91CC\uFF0C\u9ED1\u8863\u522B\u9634\u9633\u3002", "\u95E8\u524D\u89C1\u6444\u63D0\uFF0C\u767E\u4E8B\u5FC5\u5FE7\u7591\uFF0C\u76F8\u751F\u72B9\u81EA\u53EF\uFF0C\u76F8\u514B\u7978\u5FC5\u4E34\uFF0C\u6B7B\u95E8\u5E76\u76F8\u4F1A\uFF0C\u8001\u5987\u54ED\u60B2\u557C\uFF0C\u6C42\u8C0B\u5E76\u5409\u4E8B\uFF0C\u5C3D\u7686\u4E0D\u76F8\u5B9C\uFF0C\u53EA\u53EF\u85CF\u9690\u9041\uFF0C\u82E5\u52A8\u4F24\u8EAB\u75BE\u3002", "\u51FA\u5165\u4F1A\u8F69\u8F95\uFF0C\u51E1\u4E8B\u5FC5\u7F20\u7275\uFF0C\u76F8\u751F\u5168\u4E0D\u7F8E\uFF0C\u76F8\u514B\u66F4\u5FE7\u714E\uFF0C\u8FDC\u884C\u591A\u4E0D\u5229\uFF0C\u535A\u5F69\u5C3D\u8F93\u94B1\uFF0C\u4E5D\u5929\u7384\u5973\u6CD5\uFF0C\u53E5\u53E5\u4E0D\u865A\u8A00\u3002", "\u62DB\u6447\u53F7\u6728\u661F\uFF0C\u5F53\u4E4B\u4E8B\u83AB\u884C\uFF0C\u76F8\u514B\u884C\u4EBA\u963B\uFF0C\u9634\u4EBA\u53E3\u820C\u8FCE\uFF0C\u68A6\u5BD0\u591A\u60CA\u60E7\uFF0C\u5C4B\u54CD\u65A7\u81EA\u9E23\uFF0C\u9634\u9633\u6D88\u606F\u7406\uFF0C\u4E07\u6CD5\u5F17\u8FDD\u60C5\u3002", "\u4E94\u9B3C\u4E3A\u5929\u7B26\uFF0C\u5F53\u95E8\u9634\u5973\u8C0B\uFF0C\u76F8\u514B\u65E0\u597D\u4E8B\uFF0C\u884C\u8DEF\u963B\u4E2D\u9014\uFF0C\u8D70\u5931\u96BE\u5BFB\u89C5\uFF0C\u9053\u9022\u6709\u5C3C\u59D1\uFF0C\u6B64\u661F\u5F53\u95E8\u503C\uFF0C\u4E07\u4E8B\u6709\u707E\u9664\u3002", "\u795E\u5149\u8DC3\u9752\u9F99\uFF0C\u8D22\u6C14\u559C\u91CD\u91CD\uFF0C\u6295\u5165\u6709\u9152\u98DF\uFF0C\u8D4C\u5F69\u6700\u5174\u9686\uFF0C\u66F4\u9022\u76F8\u751F\u65FA\uFF0C\u4F11\u8A00\u514B\u7834\u51F6\uFF0C\u89C1\u8D35\u5B89\u8425\u5BE8\uFF0C\u4E07\u4E8B\u603B\u5409\u540C\u3002", "\u543E\u5C06\u4E3A\u54B8\u6C60\uFF0C\u5F53\u4E4B\u5C3D\u4E0D\u5B9C\uFF0C\u51FA\u5165\u591A\u4E0D\u5229\uFF0C\u76F8\u514B\u6709\u707E\u60C5\uFF0C\u8D4C\u5F69\u5168\u8F93\u5C3D\uFF0C\u6C42\u8D22\u7A7A\u624B\u56DE\uFF0C\u4ED9\u4EBA\u771F\u5999\u8BED\uFF0C\u611A\u4EBA\u83AB\u4E0E\u77E5\uFF0C\u52A8\u7528\u865A\u60CA\u9000\uFF0C\u53CD\u590D\u9006\u98CE\u5439\u3002", "\u5750\u4E34\u592A\u9634\u661F\uFF0C\u767E\u7978\u4E0D\u76F8\u4FB5\uFF0C\u6C42\u8C0B\u6089\u6210\u5C31\uFF0C\u77E5\u4EA4\u6709\u89C5\u5BFB\uFF0C\u56DE\u98CE\u5F52\u6765\u8DEF\uFF0C\u6050\u6709\u6B83\u4F0F\u8D77\uFF0C\u5BC6\u8BED\u4E2D\u8BB0\u53D6\uFF0C\u614E\u4E4E\u83AB\u8F7B\u884C\u3002", "\u8FCE\u6765\u5929\u4E59\u661F\uFF0C\u76F8\u9022\u767E\u4E8B\u5174\uFF0C\u8FD0\u7528\u548C\u5408\u5E86\uFF0C\u8336\u9152\u559C\u76F8\u8FCE\uFF0C\u6C42\u8C0B\u5E76\u5AC1\u5A36\uFF0C\u597D\u5408\u6709\u5929\u6210\uFF0C\u7978\u798F\u5982\u795E\u9A8C\uFF0C\u5409\u51F6\u751A\u5206\u660E\u3002"];
  NineStar.LUCK_QI_MEN = ["\u5927\u51F6", "\u5927\u51F6", "\u5C0F\u5409", "\u5927\u5409", "\u5927\u5409", "\u5927\u5409", "\u5C0F\u51F6", "\u5C0F\u5409", "\u5C0F\u51F6"];
  var ShuJiu = class {
    constructor(name, index) {
      this._name = name;
      this._index = index;
    }
    getName() {
      return this._name;
    }
    setName(name) {
      this._name = name;
    }
    getIndex() {
      return this._index;
    }
    setIndex(index) {
      this._index = index;
    }
    toString() {
      return this.getName();
    }
    toFullString() {
      return this.getName() + "\u7B2C" + this.getIndex() + "\u5929";
    }
  };
  var Fu = class {
    constructor(name, index) {
      this._name = name;
      this._index = index;
    }
    getName() {
      return this._name;
    }
    setName(name) {
      this._name = name;
    }
    getIndex() {
      return this._index;
    }
    setIndex(index) {
      this._index = index;
    }
    toString() {
      return this.getName();
    }
    toFullString() {
      return this.getName() + "\u7B2C" + this.getIndex() + "\u5929";
    }
  };
  var LunarMonth = class _LunarMonth {
    static fromYm(lunarYear, lunarMonth) {
      return LunarYear.fromYear(lunarYear).getMonth(lunarMonth);
    }
    constructor(lunarYear, lunarMonth, dayCount, firstJulianDay, index) {
      this._year = lunarYear;
      this._month = lunarMonth;
      this._dayCount = dayCount;
      this._firstJulianDay = firstJulianDay;
      this._index = index;
      this._zhiIndex = (Math.abs(lunarMonth) - 1 + LunarUtil.BASE_MONTH_ZHI_INDEX) % 12;
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    getIndex() {
      return this._index;
    }
    getGanIndex() {
      const offset = (LunarYear.fromYear(this._year).getGanIndex() + 1) % 5 * 2;
      return (Math.abs(this._month) - 1 + offset) % 10;
    }
    getZhiIndex() {
      return this._zhiIndex;
    }
    getGan() {
      return LunarUtil.GAN[this.getGanIndex() + 1];
    }
    getZhi() {
      return LunarUtil.ZHI[this._zhiIndex + 1];
    }
    getGanZhi() {
      return this.getGan() + this.getZhi();
    }
    isLeap() {
      return this._month < 0;
    }
    getDayCount() {
      return this._dayCount;
    }
    getFirstJulianDay() {
      return this._firstJulianDay;
    }
    getPositionXi() {
      return LunarUtil.POSITION_XI[this.getGanIndex() + 1];
    }
    getPositionXiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionXi()];
    }
    getPositionYangGui() {
      return LunarUtil.POSITION_YANG_GUI[this.getGanIndex() + 1];
    }
    getPositionYangGuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionYangGui()];
    }
    getPositionYinGui() {
      return LunarUtil.POSITION_YIN_GUI[this.getGanIndex() + 1];
    }
    getPositionYinGuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionYinGui()];
    }
    getPositionFu(sect = 2) {
      return (1 == sect ? LunarUtil.POSITION_FU : LunarUtil.POSITION_FU_2)[this.getGanIndex() + 1];
    }
    getPositionFuDesc(sect = 2) {
      return LunarUtil.POSITION_DESC[this.getPositionFu(sect)];
    }
    getPositionCai() {
      return LunarUtil.POSITION_CAI[this.getGanIndex() + 1];
    }
    getPositionCaiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionCai()];
    }
    getPositionTaiSui() {
      const m = Math.abs(this._month);
      switch (m) {
        case 1:
        case 5:
        case 9:
          return "\u826E";
        case 3:
        case 7:
        case 11:
          return "\u5764";
        case 4:
        case 8:
        case 12:
          return "\u5DFD";
      }
      return LunarUtil.POSITION_GAN[Solar.fromJulianDay(this.getFirstJulianDay()).getLunar().getMonthGanIndex()];
    }
    getPositionTaiSuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionTaiSui()];
    }
    getNineStar() {
      const index = LunarYear.fromYear(this._year).getZhiIndex() % 3;
      const m = Math.abs(this._month);
      const monthZhiIndex = (13 + m) % 12;
      let n = 27 - index * 3;
      if (monthZhiIndex < LunarUtil.BASE_MONTH_ZHI_INDEX) {
        n -= 3;
      }
      const offset = (n - monthZhiIndex) % 9;
      return NineStar.fromIndex(offset);
    }
    toString() {
      return `${this.getYear()}\u5E74${this.isLeap() ? "\u95F0" : ""}${LunarUtil.MONTH[Math.abs(this.getMonth())]}\u6708(${this.getDayCount()})\u5929`;
    }
    next(n) {
      if (0 == n) {
        return _LunarMonth.fromYm(this._year, this._month);
      } else {
        let rest = Math.abs(n);
        let ny = this._year;
        let iy = ny;
        let im = this._month;
        let index = 0;
        let months = LunarYear.fromYear(ny).getMonths();
        if (n > 0) {
          while (true) {
            const size = months.length;
            for (let i = 0; i < size; i++) {
              const m = months[i];
              if (m.getYear() === iy && m.getMonth() === im) {
                index = i;
                break;
              }
            }
            const more = size - index - 1;
            if (rest < more) {
              break;
            }
            rest -= more;
            const lastMonth = months[size - 1];
            iy = lastMonth.getYear();
            im = lastMonth.getMonth();
            ny++;
            months = LunarYear.fromYear(ny).getMonths();
          }
          return months[index + rest];
        } else {
          while (true) {
            const size = months.length;
            for (let i = 0; i < size; i++) {
              const m = months[i];
              if (m.getYear() === iy && m.getMonth() === im) {
                index = i;
                break;
              }
            }
            if (rest <= index) {
              break;
            }
            rest -= index;
            const firstMonth = months[0];
            iy = firstMonth.getYear();
            im = firstMonth.getMonth();
            ny--;
            months = LunarYear.fromYear(ny).getMonths();
          }
          return months[index - rest];
        }
      }
    }
  };
  var _ShouXingUtil = class {
    static decode(s) {
      const o = "0000000000";
      const o2 = o + o;
      s = s.replace(/J/g, "00");
      s = s.replace(/I/g, "000");
      s = s.replace(/H/g, "0000");
      s = s.replace(/G/g, "00000");
      s = s.replace(/t/g, "02");
      s = s.replace(/s/g, "002");
      s = s.replace(/r/g, "0002");
      s = s.replace(/q/g, "00002");
      s = s.replace(/p/g, "000002");
      s = s.replace(/o/g, "0000002");
      s = s.replace(/n/g, "00000002");
      s = s.replace(/m/g, "000000002");
      s = s.replace(/l/g, "0000000002");
      s = s.replace(/k/g, "01");
      s = s.replace(/j/g, "0101");
      s = s.replace(/i/g, "001");
      s = s.replace(/h/g, "001001");
      s = s.replace(/g/g, "0001");
      s = s.replace(/f/g, "00001");
      s = s.replace(/e/g, "000001");
      s = s.replace(/d/g, "0000001");
      s = s.replace(/c/g, "00000001");
      s = s.replace(/b/g, "000000001");
      s = s.replace(/a/g, "0000000001");
      s = s.replace(/A/g, o2 + o2 + o2);
      s = s.replace(/B/g, o2 + o2 + o);
      s = s.replace(/C/g, o2 + o2);
      s = s.replace(/D/g, o2 + o);
      s = s.replace(/E/g, o2);
      s = s.replace(/F/g, o);
      return s;
    }
    static nutationLon2(t) {
      let a = -1.742 * t;
      const t2 = t * t;
      let dl = 0;
      for (let i = 0, j = _ShouXingUtil.NUT_B.length; i < j; i += 5) {
        dl += (_ShouXingUtil.NUT_B[i + 3] + a) * Math.sin(_ShouXingUtil.NUT_B[i] + _ShouXingUtil.NUT_B[i + 1] * t + _ShouXingUtil.NUT_B[i + 2] * t2);
        a = 0;
      }
      return dl / 100 / _ShouXingUtil.SECOND_PER_RAD;
    }
    static eLon(t, n) {
      t /= 10;
      let v = 0, tn = 1;
      const pn = 1;
      const m0 = _ShouXingUtil.XL0[pn + 1] - _ShouXingUtil.XL0[pn];
      for (let i = 0; i < 6; i++, tn *= t) {
        const n1 = Math.floor(_ShouXingUtil.XL0[pn + i]);
        const n2 = Math.floor(_ShouXingUtil.XL0[pn + 1 + i]);
        const n0 = n2 - n1;
        if (n0 == 0) {
          continue;
        }
        let m = 0;
        if (n < 0) {
          m = n2;
        } else {
          m = Math.floor(3 * n * n0 / m0 + 0.5 + n1);
          if (i != 0) {
            m += 3;
          }
          if (m > n2) {
            m = n2;
          }
        }
        let c = 0;
        for (let j = n1; j < m; j += 3) {
          c += _ShouXingUtil.XL0[j] * Math.cos(_ShouXingUtil.XL0[j + 1] + t * _ShouXingUtil.XL0[j + 2]);
        }
        v += c * tn;
      }
      v /= _ShouXingUtil.XL0[0];
      const t2 = t * t;
      v += (-0.0728 - 2.7702 * t - 1.1019 * t2 - 0.0996 * t2 * t) / _ShouXingUtil.SECOND_PER_RAD;
      return v;
    }
    static mLon(t, n) {
      const ob = _ShouXingUtil.XL1;
      const obl = ob[0].length;
      let tn = 1;
      let v = 0;
      let t2 = t * t, t3 = t2 * t, t4 = t3 * t;
      const t5 = t4 * t;
      const tx = t - 10;
      v += (3.81034409 + 8399.684730072 * t - 3319e-8 * t2 + 311e-10 * t3 - 2033e-13 * t4) * _ShouXingUtil.SECOND_PER_RAD;
      v += 5028.792262 * t + 1.1124406 * t2 + 7699e-8 * t3 - 23479e-9 * t4 - 178e-10 * t5;
      if (tx > 0) {
        v += -0.866 + 1.43 * tx + 0.054 * tx * tx;
      }
      t2 /= 1e4;
      t3 /= 1e8;
      t4 /= 1e8;
      n *= 6;
      if (n < 0) {
        n = obl;
      }
      for (let i = 0, x = ob.length; i < x; i++, tn *= t) {
        const f = ob[i];
        const l = f.length;
        let m = Math.floor(n * l / obl + 0.5);
        if (i > 0) {
          m += 6;
        }
        if (m >= l) {
          m = l;
        }
        let c = 0;
        for (let j = 0; j < m; j += 6) {
          c += f[j] * Math.cos(f[j + 1] + t * f[j + 2] + t2 * f[j + 3] + t3 * f[j + 4] + t4 * f[j + 5]);
        }
        v += c * tn;
      }
      v /= _ShouXingUtil.SECOND_PER_RAD;
      return v;
    }
    static gxcSunLon(t) {
      const t2 = t * t;
      const v = -0.043126 + 628.301955 * t - 2732e-9 * t2;
      const e = 0.016708634 - 42037e-9 * t - 1267e-10 * t2;
      return -20.49552 * (1 + e * Math.cos(v)) / _ShouXingUtil.SECOND_PER_RAD;
    }
    static ev(t) {
      const f = 628.307585 * t;
      return 628.332 + 21 * Math.sin(1.527 + f) + 0.44 * Math.sin(1.48 + f * 2) + 0.129 * Math.sin(5.82 + f) * t + 55e-5 * Math.sin(4.21 + f) * t * t;
    }
    static saLon(t, n) {
      return _ShouXingUtil.eLon(t, n) + _ShouXingUtil.nutationLon2(t) + _ShouXingUtil.gxcSunLon(t) + Math.PI;
    }
    static dtExt(y, jsd) {
      const dy = (y - 1820) / 100;
      return -20 + jsd * dy * dy;
    }
    static dtCalc(y) {
      const size = _ShouXingUtil.DT_AT.length;
      const y0 = _ShouXingUtil.DT_AT[size - 2];
      const t0 = _ShouXingUtil.DT_AT[size - 1];
      if (y >= y0) {
        const jsd = 31;
        if (y > y0 + 100) {
          return _ShouXingUtil.dtExt(y, jsd);
        }
        return _ShouXingUtil.dtExt(y, jsd) - (_ShouXingUtil.dtExt(y0, jsd) - t0) * (y0 + 100 - y) / 100;
      }
      let i = 0;
      for (; i < size; i += 5) {
        if (y < _ShouXingUtil.DT_AT[i + 5]) {
          break;
        }
      }
      const t1 = (y - _ShouXingUtil.DT_AT[i]) / (_ShouXingUtil.DT_AT[i + 5] - _ShouXingUtil.DT_AT[i]) * 10;
      const t2 = t1 * t1;
      const t3 = t2 * t1;
      return _ShouXingUtil.DT_AT[i + 1] + _ShouXingUtil.DT_AT[i + 2] * t1 + _ShouXingUtil.DT_AT[i + 3] * t2 + _ShouXingUtil.DT_AT[i + 4] * t3;
    }
    static dtT(t) {
      return _ShouXingUtil.dtCalc(t / 365.2425 + 2e3) / _ShouXingUtil.SECOND_PER_DAY;
    }
    static mv(t) {
      let v = 8399.71 - 914 * Math.sin(0.7848 + 8328.691425 * t + 1523e-7 * t * t);
      v -= 179 * Math.sin(2.543 + 15542.7543 * t) + 160 * Math.sin(0.1874 + 7214.0629 * t) + 62 * Math.sin(3.14 + 16657.3828 * t) + 34 * Math.sin(4.827 + 16866.9323 * t) + 22 * Math.sin(4.9 + 23871.4457 * t) + 12 * Math.sin(2.59 + 14914.4523 * t) + 7 * Math.sin(0.23 + 6585.7609 * t) + 5 * Math.sin(0.9 + 25195.624 * t) + 5 * Math.sin(2.32 - 7700.3895 * t) + 5 * Math.sin(3.88 + 8956.9934 * t) + 5 * Math.sin(0.49 + 7771.3771 * t);
      return v;
    }
    static saLonT(w) {
      let v = 628.3319653318;
      let t = (w - 1.75347 - Math.PI) / v;
      v = _ShouXingUtil.ev(t);
      t += (w - _ShouXingUtil.saLon(t, 10)) / v;
      v = _ShouXingUtil.ev(t);
      t += (w - _ShouXingUtil.saLon(t, -1)) / v;
      return t;
    }
    static msaLon(t, mn, sn) {
      return _ShouXingUtil.mLon(t, mn) + -34e-7 - (_ShouXingUtil.eLon(t, sn) + _ShouXingUtil.gxcSunLon(t) + Math.PI);
    }
    static msaLonT(w) {
      let v = 7771.37714500204;
      let t = (w + 1.08472) / v;
      t += (w - _ShouXingUtil.msaLon(t, 3, 3)) / v;
      v = _ShouXingUtil.mv(t) - _ShouXingUtil.ev(t);
      t += (w - _ShouXingUtil.msaLon(t, 20, 10)) / v;
      t += (w - _ShouXingUtil.msaLon(t, -1, 60)) / v;
      return t;
    }
    static saLonT2(w) {
      const v = 628.3319653318;
      let t = (w - 1.75347 - Math.PI) / v;
      t -= (5297e-9 * t * t + 0.0334166 * Math.cos(4.669257 + 628.307585 * t) + 2061e-7 * Math.cos(2.67823 + 628.307585 * t) * t) / v;
      t += (w - _ShouXingUtil.eLon(t, 8) - Math.PI + (20.5 + 17.2 * Math.sin(2.1824 - 33.75705 * t)) / _ShouXingUtil.SECOND_PER_RAD) / v;
      return t;
    }
    static msaLonT2(w) {
      let v = 7771.37714500204;
      let t = (w + 1.08472) / v;
      let t2 = t * t;
      t -= (-3309e-8 * t2 + 0.10976 * Math.cos(0.784758 + 8328.6914246 * t + 152292e-9 * t2) + 0.02224 * Math.cos(0.1874 + 7214.0628654 * t - 21848e-8 * t2) - 0.03342 * Math.cos(4.669257 + 628.307585 * t)) / v;
      t2 = t * t;
      const l = _ShouXingUtil.mLon(t, 20) - (4.8950632 + 628.3319653318 * t + 5297e-9 * t2 + 0.0334166 * Math.cos(4.669257 + 628.307585 * t) + 2061e-7 * Math.cos(2.67823 + 628.307585 * t) * t + 349e-6 * Math.cos(4.6261 + 1256.61517 * t) - 20.5 / _ShouXingUtil.SECOND_PER_RAD);
      v = 7771.38 - 914 * Math.sin(0.7848 + 8328.691425 * t + 1523e-7 * t2) - 179 * Math.sin(2.543 + 15542.7543 * t) - 160 * Math.sin(0.1874 + 7214.0629 * t);
      t += (w - l) / v;
      return t;
    }
    static qiHigh(w) {
      let t = _ShouXingUtil.saLonT2(w) * 36525;
      t = t - _ShouXingUtil.dtT(t) + _ShouXingUtil.ONE_THIRD;
      const v = (t + 0.5) % 1 * _ShouXingUtil.SECOND_PER_DAY;
      if (v < 1200 || v > _ShouXingUtil.SECOND_PER_DAY - 1200) {
        t = _ShouXingUtil.saLonT(w) * 36525 - _ShouXingUtil.dtT(t) + _ShouXingUtil.ONE_THIRD;
      }
      return t;
    }
    static shuoHigh(w) {
      let t = _ShouXingUtil.msaLonT2(w) * 36525;
      t = t - _ShouXingUtil.dtT(t) + _ShouXingUtil.ONE_THIRD;
      const v = (t + 0.5) % 1 * _ShouXingUtil.SECOND_PER_DAY;
      if (v < 1800 || v > _ShouXingUtil.SECOND_PER_DAY - 1800) {
        t = _ShouXingUtil.msaLonT(w) * 36525 - _ShouXingUtil.dtT(t) + _ShouXingUtil.ONE_THIRD;
      }
      return t;
    }
    static qiLow(w) {
      const v = 628.3319653318;
      let t = (w - 4.895062166) / v;
      t -= (53 * t * t + 334116 * Math.cos(4.67 + 628.307585 * t) + 2061 * Math.cos(2.678 + 628.3076 * t) * t) / v / 1e7;
      const n = 4895062166e-2 + 6283319653318e-3 * t + 53 * t * t + 334166 * Math.cos(4.669257 + 628.307585 * t) + 3489 * Math.cos(4.6261 + 1256.61517 * t) + 2060.6 * Math.cos(2.67823 + 628.307585 * t) * t - 994 - 834 * Math.sin(2.1824 - 33.75705 * t);
      t -= (n / 1e7 - w) / 628.332 + (32 * (t + 1.8) * (t + 1.8) - 20) / _ShouXingUtil.SECOND_PER_DAY / 36525;
      return t * 36525 + _ShouXingUtil.ONE_THIRD;
    }
    static shuoLow(w) {
      const v = 7771.37714500204;
      let t = (w + 1.08472) / v;
      t -= (-331e-7 * t * t + 0.10976 * Math.cos(0.785 + 8328.6914 * t) + 0.02224 * Math.cos(0.187 + 7214.0629 * t) - 0.03342 * Math.cos(4.669 + 628.3076 * t)) / v + (32 * (t + 1.8) * (t + 1.8) - 20) / _ShouXingUtil.SECOND_PER_DAY / 36525;
      return t * 36525 + _ShouXingUtil.ONE_THIRD;
    }
    static calcShuo(jd) {
      const size = _ShouXingUtil.SHUO_KB.length;
      let d = 0;
      const pc = 14;
      jd += Solar.J2000;
      const f1 = _ShouXingUtil.SHUO_KB[0] - pc;
      const f2 = _ShouXingUtil.SHUO_KB[size - 1] - pc;
      const f3 = 2436935;
      if (jd < f1 || jd >= f3) {
        d = Math.floor(_ShouXingUtil.shuoHigh(Math.floor((jd + pc - 2451551) / 29.5306) * Math.PI * 2) + 0.5);
      } else if (jd >= f1 && jd < f2) {
        let i = 0;
        for (; i < size; i += 2) {
          if (jd + pc < _ShouXingUtil.SHUO_KB[i + 2]) {
            break;
          }
        }
        d = _ShouXingUtil.SHUO_KB[i] + _ShouXingUtil.SHUO_KB[i + 1] * Math.floor((jd + pc - _ShouXingUtil.SHUO_KB[i]) / _ShouXingUtil.SHUO_KB[i + 1]);
        d = Math.floor(d + 0.5);
        if (d == 1683460) {
          d++;
        }
        d -= Solar.J2000;
      } else if (jd >= f2 && jd < f3) {
        d = Math.floor(_ShouXingUtil.shuoLow(Math.floor((jd + pc - 2451551) / 29.5306) * Math.PI * 2) + 0.5);
        const from = Math.floor((jd - f2) / 29.5306);
        const n = _ShouXingUtil.SB.substring(from, from + 1);
        if ("1" == n) {
          d += 1;
        } else if ("2" == n) {
          d -= 1;
        }
      }
      return d;
    }
    static calcQi(jd) {
      const size = _ShouXingUtil.QI_KB.length;
      let d = 0;
      const pc = 7;
      jd += Solar.J2000;
      const f1 = _ShouXingUtil.QI_KB[0] - pc;
      const f2 = _ShouXingUtil.QI_KB[size - 1] - pc;
      const f3 = 2436935;
      if (jd < f1 || jd >= f3) {
        d = Math.floor(_ShouXingUtil.qiHigh(Math.floor((jd + pc - 2451259) / 365.2422 * 24) * Math.PI / 12) + 0.5);
      } else if (jd >= f1 && jd < f2) {
        let i = 0;
        for (; i < size; i += 2) {
          if (jd + pc < _ShouXingUtil.QI_KB[i + 2]) {
            break;
          }
        }
        d = _ShouXingUtil.QI_KB[i] + _ShouXingUtil.QI_KB[i + 1] * Math.floor((jd + pc - _ShouXingUtil.QI_KB[i]) / _ShouXingUtil.QI_KB[i + 1]);
        d = Math.floor(d + 0.5);
        if (d == 1683460) {
          d++;
        }
        d -= Solar.J2000;
      } else if (jd >= f2 && jd < f3) {
        d = Math.floor(_ShouXingUtil.qiLow(Math.floor((jd + pc - 2451259) / 365.2422 * 24) * Math.PI / 12) + 0.5);
        const from = Math.floor((jd - f2) / 365.2422 * 24);
        const n = _ShouXingUtil.QB.substring(from, from + 1);
        if ("1" == n) {
          d += 1;
        } else if ("2" == n) {
          d -= 1;
        }
      }
      return d;
    }
    static qiAccurate(w) {
      const t = _ShouXingUtil.saLonT(w) * 36525;
      return t - _ShouXingUtil.dtT(t) + _ShouXingUtil.ONE_THIRD;
    }
    static qiAccurate2(jd) {
      const d = Math.PI / 12;
      const w = Math.floor((jd + 293) / 365.2422 * 24) * d;
      const a = _ShouXingUtil.qiAccurate(w);
      if (a - jd > 5) {
        return _ShouXingUtil.qiAccurate(w - d);
      }
      if (a - jd < -5) {
        return _ShouXingUtil.qiAccurate(w + d);
      }
      return a;
    }
  };
  var ShouXingUtil = _ShouXingUtil;
  ShouXingUtil.ONE_THIRD = 1 / 3;
  ShouXingUtil.SECOND_PER_DAY = 86400;
  ShouXingUtil.SECOND_PER_RAD = 648e3 / Math.PI;
  ShouXingUtil.NUT_B = [
    2.1824,
    -33.75705,
    36e-6,
    -1720,
    920,
    3.5069,
    1256.66393,
    11e-6,
    -132,
    57,
    1.3375,
    16799.4182,
    -51e-6,
    -23,
    10,
    4.3649,
    -67.5141,
    72e-6,
    21,
    -9,
    0.04,
    -628.302,
    0,
    -14,
    0,
    2.36,
    8328.691,
    0,
    7,
    0,
    3.46,
    1884.966,
    0,
    -5,
    2,
    5.44,
    16833.175,
    0,
    -4,
    2,
    3.69,
    25128.11,
    0,
    -3,
    0,
    3.55,
    628.362,
    0,
    2,
    0
  ];
  ShouXingUtil.DT_AT = [
    -4e3,
    108371.7,
    -13036.8,
    392,
    0,
    -500,
    17201,
    -627.82,
    16.17,
    -0.3413,
    -150,
    12200.6,
    -346.41,
    5.403,
    -0.1593,
    150,
    9113.8,
    -328.13,
    -1.647,
    0.0377,
    500,
    5707.5,
    -391.41,
    0.915,
    0.3145,
    900,
    2203.4,
    -283.45,
    13.034,
    -0.1778,
    1300,
    490.1,
    -57.35,
    2.085,
    -72e-4,
    1600,
    120,
    -9.81,
    -1.532,
    0.1403,
    1700,
    10.2,
    -0.91,
    0.51,
    -0.037,
    1800,
    13.4,
    -0.72,
    0.202,
    -0.0193,
    1830,
    7.8,
    -1.81,
    0.416,
    -0.0247,
    1860,
    8.3,
    -0.13,
    -0.406,
    0.0292,
    1880,
    -5.4,
    0.32,
    -0.183,
    0.0173,
    1900,
    -2.3,
    2.06,
    0.169,
    -0.0135,
    1920,
    21.2,
    1.69,
    -0.304,
    0.0167,
    1940,
    24.2,
    1.22,
    -0.064,
    31e-4,
    1960,
    33.2,
    0.51,
    0.231,
    -0.0109,
    1980,
    51,
    1.29,
    -0.026,
    32e-4,
    2e3,
    63.87,
    0.1,
    0,
    0,
    2005,
    64.7,
    0.21,
    0,
    0,
    2012,
    66.8,
    0.22,
    0,
    0,
    // 2018, 69.0, 0.36, 0, 0,
    // 使用skyfeild的DE440s△T预测数据拟合
    2016,
    68.1024,
    0.5456,
    -0.0542,
    -1172e-6,
    2020,
    69.3612,
    0.0422,
    -0.0502,
    6216e-6,
    2024,
    69.1752,
    -0.0335,
    -48e-4,
    811e-6,
    2028,
    69.0206,
    -0.0275,
    55e-4,
    -14e-6,
    2032,
    68.9981,
    0.0163,
    54e-4,
    6e-6,
    2036,
    69.1498,
    0.0599,
    53e-4,
    26e-6,
    2040,
    69.4751,
    0.1035,
    51e-4,
    46e-6,
    2044,
    69.9737,
    0.1469,
    5e-3,
    66e-6,
    2048,
    70.6451,
    0.1903,
    49e-4,
    85e-6,
    2050,
    71.0457
  ];
  ShouXingUtil.XL0 = [
    1e10,
    20,
    578,
    920,
    1100,
    1124,
    1136,
    1148,
    1217,
    1226,
    1229,
    1229,
    1229,
    1229,
    1937,
    2363,
    2618,
    2633,
    2660,
    2666,
    17534704567,
    0,
    0,
    334165646,
    4.669256804,
    6283.075849991,
    3489428,
    4.6261024,
    12566.1517,
    349706,
    2.744118,
    5753.384885,
    341757,
    2.828866,
    3.523118,
    313590,
    3.62767,
    77713.771468,
    267622,
    4.418084,
    7860.419392,
    234269,
    6.135162,
    3930.209696,
    132429,
    0.742464,
    11506.76977,
    127317,
    2.037097,
    529.690965,
    119917,
    1.109629,
    1577.343542,
    99025,
    5.23268,
    5884.92685,
    90186,
    2.04505,
    26.29832,
    85722,
    3.50849,
    398.149,
    77979,
    1.17883,
    5223.69392,
    75314,
    2.53339,
    5507.55324,
    50526,
    4.58293,
    18849.22755,
    49238,
    4.20507,
    775.52261,
    35666,
    2.91954,
    0.06731,
    31709,
    5.84902,
    11790.62909,
    28413,
    1.89869,
    796.29801,
    27104,
    0.31489,
    10977.0788,
    24281,
    0.34481,
    5486.77784,
    20616,
    4.80647,
    2544.31442,
    20539,
    1.86948,
    5573.1428,
    20226,
    2.45768,
    6069.77675,
    15552,
    0.83306,
    213.2991,
    13221,
    3.41118,
    2942.46342,
    12618,
    1.08303,
    20.7754,
    11513,
    0.64545,
    0.98032,
    10285,
    0.636,
    4694.00295,
    10190,
    0.97569,
    15720.83878,
    10172,
    4.2668,
    7.11355,
    9921,
    6.2099,
    2146.1654,
    9761,
    0.681,
    155.4204,
    8580,
    5.9832,
    161000.6857,
    8513,
    1.2987,
    6275.9623,
    8471,
    3.6708,
    71430.6956,
    7964,
    1.8079,
    17260.1547,
    7876,
    3.037,
    12036.4607,
    7465,
    1.7551,
    5088.6288,
    7387,
    3.5032,
    3154.6871,
    7355,
    4.6793,
    801.8209,
    6963,
    0.833,
    9437.7629,
    6245,
    3.9776,
    8827.3903,
    6115,
    1.8184,
    7084.8968,
    5696,
    2.7843,
    6286.599,
    5612,
    4.3869,
    14143.4952,
    5558,
    3.4701,
    6279.5527,
    5199,
    0.1891,
    12139.5535,
    5161,
    1.3328,
    1748.0164,
    5115,
    0.2831,
    5856.4777,
    4900,
    0.4874,
    1194.447,
    4104,
    5.3682,
    8429.2413,
    4094,
    2.3985,
    19651.0485,
    3920,
    6.1683,
    10447.3878,
    3677,
    6.0413,
    10213.2855,
    3660,
    2.5696,
    1059.3819,
    3595,
    1.7088,
    2352.8662,
    3557,
    1.776,
    6812.7668,
    3329,
    0.5931,
    17789.8456,
    3041,
    0.4429,
    83996.8473,
    3005,
    2.7398,
    1349.8674,
    2535,
    3.1647,
    4690.4798,
    2474,
    0.2148,
    3.5904,
    2366,
    0.4847,
    8031.0923,
    2357,
    2.0653,
    3340.6124,
    2282,
    5.222,
    4705.7323,
    2189,
    5.5559,
    553.5694,
    2142,
    1.4256,
    16730.4637,
    2109,
    4.1483,
    951.7184,
    2030,
    0.3713,
    283.8593,
    1992,
    5.2221,
    12168.0027,
    1986,
    5.7747,
    6309.3742,
    1912,
    3.8222,
    23581.2582,
    1889,
    5.3863,
    149854.4001,
    1790,
    2.2149,
    13367.9726,
    1748,
    4.5605,
    135.0651,
    1622,
    5.9884,
    11769.8537,
    1508,
    4.1957,
    6256.7775,
    1442,
    4.1932,
    242.7286,
    1435,
    3.7236,
    38.0277,
    1397,
    4.4014,
    6681.2249,
    1362,
    1.8893,
    7632.9433,
    1250,
    1.1305,
    5.5229,
    1205,
    2.6223,
    955.5997,
    1200,
    1.0035,
    632.7837,
    1129,
    0.1774,
    4164.312,
    1083,
    0.3273,
    103.0928,
    1052,
    0.9387,
    11926.2544,
    1050,
    5.3591,
    1592.596,
    1033,
    6.1998,
    6438.4962,
    1001,
    6.0291,
    5746.2713,
    980,
    0.999,
    11371.705,
    980,
    5.244,
    27511.468,
    938,
    2.624,
    5760.498,
    923,
    0.483,
    522.577,
    922,
    4.571,
    4292.331,
    905,
    5.337,
    6386.169,
    862,
    4.165,
    7058.598,
    841,
    3.299,
    7234.794,
    836,
    4.539,
    25132.303,
    813,
    6.112,
    4732.031,
    812,
    6.271,
    426.598,
    801,
    5.821,
    28.449,
    787,
    0.996,
    5643.179,
    776,
    2.957,
    23013.54,
    769,
    3.121,
    7238.676,
    758,
    3.974,
    11499.656,
    735,
    4.386,
    316.392,
    731,
    0.607,
    11513.883,
    719,
    3.998,
    74.782,
    706,
    0.323,
    263.084,
    676,
    5.911,
    90955.552,
    663,
    3.665,
    17298.182,
    653,
    5.791,
    18073.705,
    630,
    4.717,
    6836.645,
    615,
    1.458,
    233141.314,
    612,
    1.075,
    19804.827,
    596,
    3.321,
    6283.009,
    596,
    2.876,
    6283.143,
    555,
    2.452,
    12352.853,
    541,
    5.392,
    419.485,
    531,
    0.382,
    31441.678,
    519,
    4.065,
    6208.294,
    513,
    2.361,
    10973.556,
    494,
    5.737,
    9917.697,
    450,
    3.272,
    11015.106,
    449,
    3.653,
    206.186,
    447,
    2.064,
    7079.374,
    435,
    4.423,
    5216.58,
    421,
    1.906,
    245.832,
    413,
    0.921,
    3738.761,
    402,
    0.84,
    20.355,
    387,
    1.826,
    11856.219,
    379,
    2.344,
    3.881,
    374,
    2.954,
    3128.389,
    370,
    5.031,
    536.805,
    365,
    1.018,
    16200.773,
    365,
    1.083,
    88860.057,
    352,
    5.978,
    3894.182,
    352,
    2.056,
    244287.6,
    351,
    3.713,
    6290.189,
    340,
    1.106,
    14712.317,
    339,
    0.978,
    8635.942,
    339,
    3.202,
    5120.601,
    333,
    0.837,
    6496.375,
    325,
    3.479,
    6133.513,
    316,
    5.089,
    21228.392,
    316,
    1.328,
    10873.986,
    309,
    3.646,
    10.637,
    303,
    1.802,
    35371.887,
    296,
    3.397,
    9225.539,
    288,
    6.026,
    154717.61,
    281,
    2.585,
    14314.168,
    262,
    3.856,
    266.607,
    262,
    2.579,
    22483.849,
    257,
    1.561,
    23543.231,
    255,
    3.949,
    1990.745,
    251,
    3.744,
    10575.407,
    240,
    1.161,
    10984.192,
    238,
    0.106,
    7.046,
    236,
    4.272,
    6040.347,
    234,
    3.577,
    10969.965,
    211,
    3.714,
    65147.62,
    210,
    0.754,
    13521.751,
    207,
    4.228,
    5650.292,
    202,
    0.814,
    170.673,
    201,
    4.629,
    6037.244,
    200,
    0.381,
    6172.87,
    199,
    3.933,
    6206.81,
    199,
    5.197,
    6262.3,
    197,
    1.046,
    18209.33,
    195,
    1.07,
    5230.807,
    195,
    4.869,
    36.028,
    194,
    4.313,
    6244.943,
    192,
    1.229,
    709.933,
    192,
    5.595,
    6282.096,
    192,
    0.602,
    6284.056,
    189,
    3.744,
    23.878,
    188,
    1.904,
    15.252,
    188,
    0.867,
    22003.915,
    182,
    3.681,
    15110.466,
    181,
    0.491,
    1.484,
    179,
    3.222,
    39302.097,
    179,
    1.259,
    12559.038,
    62833196674749,
    0,
    0,
    20605886,
    2.67823456,
    6283.07584999,
    430343,
    2.635127,
    12566.1517,
    42526,
    1.59047,
    3.52312,
    11926,
    5.79557,
    26.29832,
    10898,
    2.96618,
    1577.34354,
    9348,
    2.5921,
    18849.2275,
    7212,
    1.1385,
    529.691,
    6777,
    1.8747,
    398.149,
    6733,
    4.4092,
    5507.5532,
    5903,
    2.888,
    5223.6939,
    5598,
    2.1747,
    155.4204,
    4541,
    0.398,
    796.298,
    3637,
    0.4662,
    775.5226,
    2896,
    2.6471,
    7.1135,
    2084,
    5.3414,
    0.9803,
    1910,
    1.8463,
    5486.7778,
    1851,
    4.9686,
    213.2991,
    1729,
    2.9912,
    6275.9623,
    1623,
    0.0322,
    2544.3144,
    1583,
    1.4305,
    2146.1654,
    1462,
    1.2053,
    10977.0788,
    1246,
    2.8343,
    1748.0164,
    1188,
    3.258,
    5088.6288,
    1181,
    5.2738,
    1194.447,
    1151,
    2.075,
    4694.003,
    1064,
    0.7661,
    553.5694,
    997,
    1.303,
    6286.599,
    972,
    4.239,
    1349.867,
    945,
    2.7,
    242.729,
    858,
    5.645,
    951.718,
    758,
    5.301,
    2352.866,
    639,
    2.65,
    9437.763,
    610,
    4.666,
    4690.48,
    583,
    1.766,
    1059.382,
    531,
    0.909,
    3154.687,
    522,
    5.661,
    71430.696,
    520,
    1.854,
    801.821,
    504,
    1.425,
    6438.496,
    433,
    0.241,
    6812.767,
    426,
    0.774,
    10447.388,
    413,
    5.24,
    7084.897,
    374,
    2.001,
    8031.092,
    356,
    2.429,
    14143.495,
    350,
    4.8,
    6279.553,
    337,
    0.888,
    12036.461,
    337,
    3.862,
    1592.596,
    325,
    3.4,
    7632.943,
    322,
    0.616,
    8429.241,
    318,
    3.188,
    4705.732,
    297,
    6.07,
    4292.331,
    295,
    1.431,
    5746.271,
    290,
    2.325,
    20.355,
    275,
    0.935,
    5760.498,
    270,
    4.804,
    7234.794,
    253,
    6.223,
    6836.645,
    228,
    5.003,
    17789.846,
    225,
    5.672,
    11499.656,
    215,
    5.202,
    11513.883,
    208,
    3.955,
    10213.286,
    208,
    2.268,
    522.577,
    206,
    2.224,
    5856.478,
    206,
    2.55,
    25132.303,
    203,
    0.91,
    6256.778,
    189,
    0.532,
    3340.612,
    188,
    4.735,
    83996.847,
    179,
    1.474,
    4164.312,
    178,
    3.025,
    5.523,
    177,
    3.026,
    5753.385,
    159,
    4.637,
    3.286,
    157,
    6.124,
    5216.58,
    155,
    3.077,
    6681.225,
    154,
    4.2,
    13367.973,
    143,
    1.191,
    3894.182,
    138,
    3.093,
    135.065,
    136,
    4.245,
    426.598,
    134,
    5.765,
    6040.347,
    128,
    3.085,
    5643.179,
    127,
    2.092,
    6290.189,
    125,
    3.077,
    11926.254,
    125,
    3.445,
    536.805,
    114,
    3.244,
    12168.003,
    112,
    2.318,
    16730.464,
    111,
    3.901,
    11506.77,
    111,
    5.32,
    23.878,
    105,
    3.75,
    7860.419,
    103,
    2.447,
    1990.745,
    96,
    0.82,
    3.88,
    96,
    4.08,
    6127.66,
    91,
    5.42,
    206.19,
    91,
    0.42,
    7079.37,
    88,
    5.17,
    11790.63,
    81,
    0.34,
    9917.7,
    80,
    3.89,
    10973.56,
    78,
    2.4,
    1589.07,
    78,
    2.58,
    11371.7,
    77,
    3.98,
    955.6,
    77,
    3.36,
    36.03,
    76,
    1.3,
    103.09,
    75,
    5.18,
    10969.97,
    75,
    4.96,
    6496.37,
    73,
    5.21,
    38.03,
    72,
    2.65,
    6309.37,
    70,
    5.61,
    3738.76,
    69,
    2.6,
    3496.03,
    69,
    0.39,
    15.25,
    69,
    2.78,
    20.78,
    65,
    1.13,
    7058.6,
    64,
    4.28,
    28.45,
    61,
    5.63,
    10984.19,
    60,
    0.73,
    419.48,
    60,
    5.28,
    10575.41,
    58,
    5.55,
    17298.18,
    58,
    3.19,
    4732.03,
    5291887,
    0,
    0,
    871984,
    1.072097,
    6283.07585,
    30913,
    0.86729,
    12566.1517,
    2734,
    0.053,
    3.5231,
    1633,
    5.1883,
    26.2983,
    1575,
    3.6846,
    155.4204,
    954,
    0.757,
    18849.228,
    894,
    2.057,
    77713.771,
    695,
    0.827,
    775.523,
    506,
    4.663,
    1577.344,
    406,
    1.031,
    7.114,
    381,
    3.441,
    5573.143,
    346,
    5.141,
    796.298,
    317,
    6.053,
    5507.553,
    302,
    1.192,
    242.729,
    289,
    6.117,
    529.691,
    271,
    0.306,
    398.149,
    254,
    2.28,
    553.569,
    237,
    4.381,
    5223.694,
    208,
    3.754,
    0.98,
    168,
    0.902,
    951.718,
    153,
    5.759,
    1349.867,
    145,
    4.364,
    1748.016,
    134,
    3.721,
    1194.447,
    125,
    2.948,
    6438.496,
    122,
    2.973,
    2146.165,
    110,
    1.271,
    161000.686,
    104,
    0.604,
    3154.687,
    100,
    5.986,
    6286.599,
    92,
    4.8,
    5088.63,
    89,
    5.23,
    7084.9,
    83,
    3.31,
    213.3,
    76,
    3.42,
    5486.78,
    71,
    6.19,
    4690.48,
    68,
    3.43,
    4694,
    65,
    1.6,
    2544.31,
    64,
    1.98,
    801.82,
    61,
    2.48,
    10977.08,
    50,
    1.44,
    6836.65,
    49,
    2.34,
    1592.6,
    46,
    1.31,
    4292.33,
    46,
    3.81,
    149854.4,
    43,
    0.04,
    7234.79,
    40,
    4.94,
    7632.94,
    39,
    1.57,
    71430.7,
    38,
    3.17,
    6309.37,
    35,
    0.99,
    6040.35,
    35,
    0.67,
    1059.38,
    31,
    3.18,
    2352.87,
    31,
    3.55,
    8031.09,
    30,
    1.92,
    10447.39,
    30,
    2.52,
    6127.66,
    28,
    4.42,
    9437.76,
    28,
    2.71,
    3894.18,
    27,
    0.67,
    25132.3,
    26,
    5.27,
    6812.77,
    25,
    0.55,
    6279.55,
    23,
    1.38,
    4705.73,
    22,
    0.64,
    6256.78,
    20,
    6.07,
    640.88,
    28923,
    5.84384,
    6283.07585,
    3496,
    0,
    0,
    1682,
    5.4877,
    12566.1517,
    296,
    5.196,
    155.42,
    129,
    4.722,
    3.523,
    71,
    5.3,
    18849.23,
    64,
    5.97,
    242.73,
    40,
    3.79,
    553.57,
    11408,
    3.14159,
    0,
    772,
    4.134,
    6283.076,
    77,
    3.84,
    12566.15,
    42,
    0.42,
    155.42,
    88,
    3.14,
    0,
    17,
    2.77,
    6283.08,
    5,
    2.01,
    155.42,
    3,
    2.21,
    12566.15,
    27962,
    3.1987,
    84334.66158,
    10164,
    5.42249,
    5507.55324,
    8045,
    3.8801,
    5223.6939,
    4381,
    3.7044,
    2352.8662,
    3193,
    4.0003,
    1577.3435,
    2272,
    3.9847,
    1047.7473,
    1814,
    4.9837,
    6283.0758,
    1639,
    3.5646,
    5856.4777,
    1444,
    3.7028,
    9437.7629,
    1430,
    3.4112,
    10213.2855,
    1125,
    4.8282,
    14143.4952,
    1090,
    2.0857,
    6812.7668,
    1037,
    4.0566,
    71092.8814,
    971,
    3.473,
    4694.003,
    915,
    1.142,
    6620.89,
    878,
    4.44,
    5753.385,
    837,
    4.993,
    7084.897,
    770,
    5.554,
    167621.576,
    719,
    3.602,
    529.691,
    692,
    4.326,
    6275.962,
    558,
    4.41,
    7860.419,
    529,
    2.484,
    4705.732,
    521,
    6.25,
    18073.705,
    903,
    3.897,
    5507.553,
    618,
    1.73,
    5223.694,
    380,
    5.244,
    2352.866,
    166,
    1.627,
    84334.662,
    10001398880,
    0,
    0,
    167069963,
    3.098463508,
    6283.075849991,
    1395602,
    3.0552461,
    12566.1517,
    308372,
    5.198467,
    77713.771468,
    162846,
    1.173877,
    5753.384885,
    157557,
    2.846852,
    7860.419392,
    92480,
    5.45292,
    11506.76977,
    54244,
    4.56409,
    3930.2097,
    47211,
    3.661,
    5884.92685,
    34598,
    0.96369,
    5507.55324,
    32878,
    5.89984,
    5223.69392,
    30678,
    0.29867,
    5573.1428,
    24319,
    4.2735,
    11790.62909,
    21183,
    5.84715,
    1577.34354,
    18575,
    5.02194,
    10977.0788,
    17484,
    3.01194,
    18849.22755,
    10984,
    5.05511,
    5486.77784,
    9832,
    0.8868,
    6069.7768,
    8650,
    5.6896,
    15720.8388,
    8583,
    1.2708,
    161000.6857,
    6490,
    0.2725,
    17260.1547,
    6292,
    0.9218,
    529.691,
    5706,
    2.0137,
    83996.8473,
    5574,
    5.2416,
    71430.6956,
    4938,
    3.245,
    2544.3144,
    4696,
    2.5781,
    775.5226,
    4466,
    5.5372,
    9437.7629,
    4252,
    6.0111,
    6275.9623,
    3897,
    5.3607,
    4694.003,
    3825,
    2.3926,
    8827.3903,
    3749,
    0.8295,
    19651.0485,
    3696,
    4.9011,
    12139.5535,
    3566,
    1.6747,
    12036.4607,
    3454,
    1.8427,
    2942.4634,
    3319,
    0.2437,
    7084.8968,
    3192,
    0.1837,
    5088.6288,
    3185,
    1.7778,
    398.149,
    2846,
    1.2134,
    6286.599,
    2779,
    1.8993,
    6279.5527,
    2628,
    4.589,
    10447.3878,
    2460,
    3.7866,
    8429.2413,
    2393,
    4.996,
    5856.4777,
    2359,
    0.2687,
    796.298,
    2329,
    2.8078,
    14143.4952,
    2210,
    1.95,
    3154.6871,
    2035,
    4.6527,
    2146.1654,
    1951,
    5.3823,
    2352.8662,
    1883,
    0.6731,
    149854.4001,
    1833,
    2.2535,
    23581.2582,
    1796,
    0.1987,
    6812.7668,
    1731,
    6.152,
    16730.4637,
    1717,
    4.4332,
    10213.2855,
    1619,
    5.2316,
    17789.8456,
    1381,
    5.1896,
    8031.0923,
    1364,
    3.6852,
    4705.7323,
    1314,
    0.6529,
    13367.9726,
    1041,
    4.3329,
    11769.8537,
    1017,
    1.5939,
    4690.4798,
    998,
    4.201,
    6309.374,
    966,
    3.676,
    27511.468,
    874,
    6.064,
    1748.016,
    779,
    3.674,
    12168.003,
    771,
    0.312,
    7632.943,
    756,
    2.626,
    6256.778,
    746,
    5.648,
    11926.254,
    693,
    2.924,
    6681.225,
    680,
    1.423,
    23013.54,
    674,
    0.563,
    3340.612,
    663,
    5.661,
    11371.705,
    659,
    3.136,
    801.821,
    648,
    2.65,
    19804.827,
    615,
    3.029,
    233141.314,
    612,
    5.134,
    1194.447,
    563,
    4.341,
    90955.552,
    552,
    2.091,
    17298.182,
    534,
    5.1,
    31441.678,
    531,
    2.407,
    11499.656,
    523,
    4.624,
    6438.496,
    513,
    5.324,
    11513.883,
    477,
    0.256,
    11856.219,
    461,
    1.722,
    7234.794,
    458,
    3.766,
    6386.169,
    458,
    4.466,
    5746.271,
    423,
    1.055,
    5760.498,
    422,
    1.557,
    7238.676,
    415,
    2.599,
    7058.598,
    401,
    3.03,
    1059.382,
    397,
    1.201,
    1349.867,
    379,
    4.907,
    4164.312,
    360,
    5.707,
    5643.179,
    352,
    3.626,
    244287.6,
    348,
    0.761,
    10973.556,
    342,
    3.001,
    4292.331,
    336,
    4.546,
    4732.031,
    334,
    3.138,
    6836.645,
    324,
    4.164,
    9917.697,
    316,
    1.691,
    11015.106,
    307,
    0.238,
    35371.887,
    298,
    1.306,
    6283.143,
    298,
    1.75,
    6283.009,
    293,
    5.738,
    16200.773,
    286,
    5.928,
    14712.317,
    281,
    3.515,
    21228.392,
    280,
    5.663,
    8635.942,
    277,
    0.513,
    26.298,
    268,
    4.207,
    18073.705,
    266,
    0.9,
    12352.853,
    260,
    2.962,
    25132.303,
    255,
    2.477,
    6208.294,
    242,
    2.8,
    709.933,
    231,
    1.054,
    22483.849,
    229,
    1.07,
    14314.168,
    216,
    1.314,
    154717.61,
    215,
    6.038,
    10873.986,
    200,
    0.561,
    7079.374,
    198,
    2.614,
    951.718,
    197,
    4.369,
    167283.762,
    186,
    2.861,
    5216.58,
    183,
    1.66,
    39302.097,
    183,
    5.912,
    3738.761,
    175,
    2.145,
    6290.189,
    173,
    2.168,
    10575.407,
    171,
    3.702,
    1592.596,
    171,
    1.343,
    3128.389,
    164,
    5.55,
    6496.375,
    164,
    5.856,
    10984.192,
    161,
    1.998,
    10969.965,
    161,
    1.909,
    6133.513,
    157,
    4.955,
    25158.602,
    154,
    6.216,
    23543.231,
    153,
    5.357,
    13521.751,
    150,
    5.77,
    18209.33,
    150,
    5.439,
    155.42,
    139,
    1.778,
    9225.539,
    139,
    1.626,
    5120.601,
    128,
    2.46,
    13916.019,
    123,
    0.717,
    143571.324,
    122,
    2.654,
    88860.057,
    121,
    4.414,
    3894.182,
    121,
    1.192,
    3.523,
    120,
    4.03,
    553.569,
    119,
    1.513,
    17654.781,
    117,
    3.117,
    14945.316,
    113,
    2.698,
    6040.347,
    110,
    3.085,
    43232.307,
    109,
    0.998,
    955.6,
    108,
    2.939,
    17256.632,
    107,
    5.285,
    65147.62,
    103,
    0.139,
    11712.955,
    103,
    5.85,
    213.299,
    102,
    3.046,
    6037.244,
    101,
    2.842,
    8662.24,
    100,
    3.626,
    6262.3,
    98,
    2.36,
    6206.81,
    98,
    5.11,
    6172.87,
    98,
    2,
    15110.47,
    97,
    2.67,
    5650.29,
    97,
    2.75,
    6244.94,
    96,
    4.02,
    6282.1,
    96,
    5.31,
    6284.06,
    92,
    0.1,
    29088.81,
    85,
    3.26,
    20426.57,
    84,
    2.6,
    28766.92,
    81,
    3.58,
    10177.26,
    80,
    5.81,
    5230.81,
    78,
    2.53,
    16496.36,
    77,
    4.06,
    6127.66,
    73,
    0.04,
    5481.25,
    72,
    5.96,
    12559.04,
    72,
    5.92,
    4136.91,
    71,
    5.49,
    22003.91,
    70,
    3.41,
    7.11,
    69,
    0.62,
    11403.68,
    69,
    3.9,
    1589.07,
    69,
    1.96,
    12416.59,
    69,
    4.51,
    426.6,
    67,
    1.61,
    11087.29,
    66,
    4.5,
    47162.52,
    66,
    5.08,
    283.86,
    66,
    4.32,
    16858.48,
    65,
    1.04,
    6062.66,
    64,
    1.59,
    18319.54,
    63,
    5.7,
    45892.73,
    63,
    4.6,
    66567.49,
    63,
    3.82,
    13517.87,
    62,
    2.62,
    11190.38,
    61,
    1.54,
    33019.02,
    60,
    5.58,
    10344.3,
    60,
    5.38,
    316428.23,
    60,
    5.78,
    632.78,
    59,
    6.12,
    9623.69,
    57,
    0.16,
    17267.27,
    57,
    3.86,
    6076.89,
    57,
    1.98,
    7668.64,
    56,
    4.78,
    20199.09,
    55,
    4.56,
    18875.53,
    55,
    3.51,
    17253.04,
    54,
    3.07,
    226858.24,
    54,
    4.83,
    18422.63,
    53,
    5.02,
    12132.44,
    52,
    3.63,
    5333.9,
    52,
    0.97,
    155427.54,
    51,
    3.36,
    20597.24,
    50,
    0.99,
    11609.86,
    50,
    2.21,
    1990.75,
    48,
    1.62,
    12146.67,
    48,
    1.17,
    12569.67,
    47,
    4.62,
    5436.99,
    47,
    1.81,
    12562.63,
    47,
    0.59,
    21954.16,
    47,
    0.76,
    7342.46,
    46,
    0.27,
    4590.91,
    46,
    3.77,
    156137.48,
    45,
    5.66,
    10454.5,
    44,
    5.84,
    3496.03,
    43,
    0.24,
    17996.03,
    41,
    5.93,
    51092.73,
    41,
    4.21,
    12592.45,
    40,
    5.14,
    1551.05,
    40,
    5.28,
    15671.08,
    39,
    3.69,
    18052.93,
    39,
    4.94,
    24356.78,
    38,
    2.72,
    11933.37,
    38,
    5.23,
    7477.52,
    38,
    4.99,
    9779.11,
    37,
    3.7,
    9388.01,
    37,
    4.44,
    4535.06,
    36,
    2.16,
    28237.23,
    36,
    2.54,
    242.73,
    36,
    0.22,
    5429.88,
    35,
    6.15,
    19800.95,
    35,
    2.92,
    36949.23,
    34,
    5.63,
    2379.16,
    34,
    5.73,
    16460.33,
    34,
    5.11,
    5849.36,
    33,
    6.19,
    6268.85,
    10301861,
    1.1074897,
    6283.07584999,
    172124,
    1.064423,
    12566.1517,
    70222,
    3.14159,
    0,
    3235,
    1.0217,
    18849.2275,
    3080,
    2.8435,
    5507.5532,
    2497,
    1.3191,
    5223.6939,
    1849,
    1.4243,
    1577.3435,
    1008,
    5.9138,
    10977.0788,
    865,
    1.42,
    6275.962,
    863,
    0.271,
    5486.778,
    507,
    1.686,
    5088.629,
    499,
    6.014,
    6286.599,
    467,
    5.987,
    529.691,
    440,
    0.518,
    4694.003,
    410,
    1.084,
    9437.763,
    387,
    4.75,
    2544.314,
    375,
    5.071,
    796.298,
    352,
    0.023,
    83996.847,
    344,
    0.949,
    71430.696,
    341,
    5.412,
    775.523,
    322,
    6.156,
    2146.165,
    286,
    5.484,
    10447.388,
    284,
    3.42,
    2352.866,
    255,
    6.132,
    6438.496,
    252,
    0.243,
    398.149,
    243,
    3.092,
    4690.48,
    225,
    3.689,
    7084.897,
    220,
    4.952,
    6812.767,
    219,
    0.42,
    8031.092,
    209,
    1.282,
    1748.016,
    193,
    5.314,
    8429.241,
    185,
    1.82,
    7632.943,
    175,
    3.229,
    6279.553,
    173,
    1.537,
    4705.732,
    158,
    4.097,
    11499.656,
    158,
    5.539,
    3154.687,
    150,
    3.633,
    11513.883,
    148,
    3.222,
    7234.794,
    147,
    3.653,
    1194.447,
    144,
    0.817,
    14143.495,
    135,
    6.151,
    5746.271,
    134,
    4.644,
    6836.645,
    128,
    2.693,
    1349.867,
    123,
    5.65,
    5760.498,
    118,
    2.577,
    13367.973,
    113,
    3.357,
    17789.846,
    110,
    4.497,
    4292.331,
    108,
    5.828,
    12036.461,
    102,
    5.621,
    6256.778,
    99,
    1.14,
    1059.38,
    98,
    0.66,
    5856.48,
    93,
    2.32,
    10213.29,
    92,
    0.77,
    16730.46,
    88,
    1.5,
    11926.25,
    86,
    1.42,
    5753.38,
    85,
    0.66,
    155.42,
    81,
    1.64,
    6681.22,
    80,
    4.11,
    951.72,
    66,
    4.55,
    5216.58,
    65,
    0.98,
    25132.3,
    64,
    4.19,
    6040.35,
    64,
    0.52,
    6290.19,
    63,
    1.51,
    5643.18,
    59,
    6.18,
    4164.31,
    57,
    2.3,
    10973.56,
    55,
    2.32,
    11506.77,
    55,
    2.2,
    1592.6,
    55,
    5.27,
    3340.61,
    54,
    5.54,
    553.57,
    53,
    5.04,
    9917.7,
    53,
    0.92,
    11371.7,
    52,
    3.98,
    17298.18,
    52,
    3.6,
    10969.97,
    49,
    5.91,
    3894.18,
    49,
    2.51,
    6127.66,
    48,
    1.67,
    12168,
    46,
    0.31,
    801.82,
    42,
    3.7,
    10575.41,
    42,
    4.05,
    10984.19,
    40,
    2.17,
    7860.42,
    40,
    4.17,
    26.3,
    38,
    5.82,
    7058.6,
    37,
    3.39,
    6496.37,
    36,
    1.08,
    6309.37,
    36,
    5.34,
    7079.37,
    34,
    3.62,
    11790.63,
    32,
    0.32,
    16200.77,
    31,
    4.24,
    3738.76,
    29,
    4.55,
    11856.22,
    29,
    1.26,
    8635.94,
    27,
    3.45,
    5884.93,
    26,
    5.08,
    10177.26,
    26,
    5.38,
    21228.39,
    24,
    2.26,
    11712.96,
    24,
    1.05,
    242.73,
    24,
    5.59,
    6069.78,
    23,
    3.63,
    6284.06,
    23,
    1.64,
    4732.03,
    22,
    3.46,
    213.3,
    21,
    1.05,
    3496.03,
    21,
    3.92,
    13916.02,
    21,
    4.01,
    5230.81,
    20,
    5.16,
    12352.85,
    20,
    0.69,
    1990.75,
    19,
    2.73,
    6062.66,
    19,
    5.01,
    11015.11,
    18,
    6.04,
    6283.01,
    18,
    2.85,
    7238.68,
    18,
    5.6,
    6283.14,
    18,
    5.16,
    17253.04,
    18,
    2.54,
    14314.17,
    17,
    1.58,
    7.11,
    17,
    0.98,
    3930.21,
    17,
    4.75,
    17267.27,
    16,
    2.19,
    6076.89,
    16,
    2.19,
    18073.7,
    16,
    6.12,
    3.52,
    16,
    4.61,
    9623.69,
    16,
    3.4,
    16496.36,
    15,
    0.19,
    9779.11,
    15,
    5.3,
    13517.87,
    15,
    4.26,
    3128.39,
    15,
    0.81,
    709.93,
    14,
    0.5,
    25158.6,
    14,
    4.38,
    4136.91,
    13,
    0.98,
    65147.62,
    13,
    3.31,
    154717.61,
    13,
    2.11,
    1589.07,
    13,
    1.92,
    22483.85,
    12,
    6.03,
    9225.54,
    12,
    1.53,
    12559.04,
    12,
    5.82,
    6282.1,
    12,
    5.61,
    5642.2,
    12,
    2.38,
    167283.76,
    12,
    0.39,
    12132.44,
    12,
    3.98,
    4686.89,
    12,
    5.81,
    12569.67,
    12,
    0.56,
    5849.36,
    11,
    0.45,
    6172.87,
    11,
    5.8,
    16858.48,
    11,
    6.22,
    12146.67,
    11,
    2.27,
    5429.88,
    435939,
    5.784551,
    6283.07585,
    12363,
    5.57935,
    12566.1517,
    1234,
    3.1416,
    0,
    879,
    3.628,
    77713.771,
    569,
    1.87,
    5573.143,
    330,
    5.47,
    18849.228,
    147,
    4.48,
    5507.553,
    110,
    2.842,
    161000.686,
    101,
    2.815,
    5223.694,
    85,
    3.11,
    1577.34,
    65,
    5.47,
    775.52,
    61,
    1.38,
    6438.5,
    50,
    4.42,
    6286.6,
    47,
    3.66,
    7084.9,
    46,
    5.39,
    149854.4,
    42,
    0.9,
    10977.08,
    40,
    3.2,
    5088.63,
    35,
    1.81,
    5486.78,
    32,
    5.35,
    3154.69,
    30,
    3.52,
    796.3,
    29,
    4.62,
    4690.48,
    28,
    1.84,
    4694,
    27,
    3.14,
    71430.7,
    27,
    6.17,
    6836.65,
    26,
    1.42,
    2146.17,
    25,
    2.81,
    1748.02,
    24,
    2.18,
    155.42,
    23,
    4.76,
    7234.79,
    21,
    3.38,
    7632.94,
    21,
    0.22,
    4705.73,
    20,
    4.22,
    1349.87,
    20,
    2.01,
    1194.45,
    20,
    4.58,
    529.69,
    19,
    1.59,
    6309.37,
    18,
    5.7,
    6040.35,
    18,
    6.03,
    4292.33,
    17,
    2.9,
    9437.76,
    17,
    2,
    8031.09,
    17,
    5.78,
    83996.85,
    16,
    0.05,
    2544.31,
    15,
    0.95,
    6127.66,
    14,
    0.36,
    10447.39,
    14,
    1.48,
    2352.87,
    13,
    0.77,
    553.57,
    13,
    5.48,
    951.72,
    13,
    5.27,
    6279.55,
    13,
    3.76,
    6812.77,
    11,
    5.41,
    6256.78,
    10,
    0.68,
    1592.6,
    10,
    4.95,
    398.15,
    10,
    1.15,
    3894.18,
    10,
    5.2,
    244287.6,
    10,
    1.94,
    11856.22,
    9,
    5.39,
    25132.3,
    8,
    6.18,
    1059.38,
    8,
    0.69,
    8429.24,
    8,
    5.85,
    242.73,
    7,
    5.26,
    14143.5,
    7,
    0.52,
    801.82,
    6,
    2.24,
    8635.94,
    6,
    4,
    13367.97,
    6,
    2.77,
    90955.55,
    6,
    5.17,
    7058.6,
    5,
    1.46,
    233141.31,
    5,
    4.13,
    7860.42,
    5,
    3.91,
    26.3,
    5,
    3.89,
    12036.46,
    5,
    5.58,
    6290.19,
    5,
    5.54,
    1990.75,
    5,
    0.83,
    11506.77,
    5,
    6.22,
    6681.22,
    4,
    5.26,
    10575.41,
    4,
    1.91,
    7477.52,
    4,
    0.43,
    10213.29,
    4,
    1.09,
    709.93,
    4,
    5.09,
    11015.11,
    4,
    4.22,
    88860.06,
    4,
    3.57,
    7079.37,
    4,
    1.98,
    6284.06,
    4,
    3.93,
    10973.56,
    4,
    6.18,
    9917.7,
    4,
    0.36,
    10177.26,
    4,
    2.75,
    3738.76,
    4,
    3.33,
    5643.18,
    4,
    5.36,
    25158.6,
    14459,
    4.27319,
    6283.07585,
    673,
    3.917,
    12566.152,
    77,
    0,
    0,
    25,
    3.73,
    18849.23,
    4,
    2.8,
    6286.6,
    386,
    2.564,
    6283.076,
    31,
    2.27,
    12566.15,
    5,
    3.44,
    5573.14,
    2,
    2.05,
    18849.23,
    1,
    2.06,
    77713.77,
    1,
    4.41,
    161000.69,
    1,
    3.82,
    149854.4,
    1,
    4.08,
    6127.66,
    1,
    5.26,
    6438.5,
    9,
    1.22,
    6283.08,
    1,
    0.66,
    12566.15
  ];
  ShouXingUtil.XL1 = [
    [22639.586, 0.78475822, 8328.691424623, 1.5229241, 25.0719, -0.123598, 4586.438, 0.1873974, 7214.06286536, -2.184756, -18.86, 0.0828, 2369.914, 2.542952, 15542.75428998, -0.661832, 6.212, -0.0408, 769.026, 3.140313, 16657.38284925, 3.04585, 50.144, -0.2472, 666.418, 1.527671, 628.30195521, -0.02664, 0.062, -54e-4, 411.596, 4.826607, 16866.932315, -1.28012, -1.07, -59e-4, 211.656, 4.115028, -1114.6285593, -3.70768, -43.93, 0.2064, 205.436, 0.230523, 6585.7609101, -2.15812, -18.92, 0.0882, 191.956, 4.898507, 23871.4457146, 0.86109, 31.28, -0.164, 164.729, 2.586078, 14914.4523348, -0.6352, 6.15, -0.035, 147.321, 5.4553, -7700.3894694, -1.5496, -25.01, 0.118, 124.988, 0.48608, 7771.377145, -0.3309, 3.11, -0.02, 109.38, 3.88323, 8956.9933798, 1.4963, 25.13, -0.129, 55.177, 5.57033, -1324.178025, 0.6183, 7.3, -0.035, 45.1, 0.89898, 25195.62374, 0.2428, 24, -0.129, 39.533, 3.81213, -8538.24089, 2.803, 26.1, -0.118, 38.43, 4.30115, 22756.817155, -2.8466, -12.6, 0.042, 36.124, 5.49587, 24986.074274, 4.5688, 75.2, -0.371, 30.773, 1.94559, 14428.125731, -4.3695, -37.7, 0.166, 28.397, 3.28586, 7842.364821, -2.2114, -18.8, 0.077, 24.358, 5.64142, 16171.056245, -0.6885, 6.3, -0.046, 18.585, 4.41371, -557.31428, -1.8538, -22, 0.1, 17.954, 3.58454, 8399.6791, -0.3576, 3.2, -0.03, 14.53, 4.9416, 23243.143759, 0.888, 31.2, -0.16, 14.38, 0.9709, 32200.137139, 2.384, 56.4, -0.29, 14.251, 5.7641, -2.3012, 1.523, 25.1, -0.12, 13.899, 0.3735, 31085.50858, -1.324, 12.4, -0.08, 13.194, 1.7595, -9443.319984, -5.231, -69, 0.33, 9.679, 3.0997, -16029.080894, -3.072, -50.1, 0.24, 9.366, 0.3016, 24080.99518, -3.465, -19.9, 0.08, 8.606, 4.1582, -1742.930514, -3.681, -44, 0.21, 8.453, 2.8416, 16100.06857, 1.192, 28.2, -0.14, 8.05, 2.6292, 14286.15038, -0.609, 6.1, -0.03, 7.63, 6.2388, 17285.684804, 3.019, 50.2, -0.25, 7.447, 1.4845, 1256.60391, -0.053, 0.1, -0.01, 7.371, 0.2736, 5957.458955, -2.131, -19, 0.09, 7.063, 5.6715, 33.757047, -0.308, -3.6, 0.02, 6.383, 4.7843, 7004.5134, 2.141, 32.4, -0.16, 5.742, 2.6572, 32409.686605, -1.942, 5, -0.05, 4.374, 4.3443, 22128.5152, -2.82, -13, 0.05, 3.998, 3.2545, 33524.31516, 1.766, 49, -0.25, 3.21, 2.2443, 14985.44001, -2.516, -16, 0.06, 2.915, 1.7138, 24499.74767, 0.834, 31, -0.17, 2.732, 1.9887, 13799.82378, -4.343, -38, 0.17, 2.568, 5.4122, -7072.08751, -1.576, -25, 0.11, 2.521, 3.2427, 8470.66678, -2.238, -19, 0.07, 2.489, 4.0719, -486.3266, -3.734, -44, 0.2, 2.146, 5.6135, -1952.47998, 0.645, 7, -0.03, 1.978, 2.7291, 39414.2, 0.199, 37, -0.21, 1.934, 1.5682, 33314.7657, 6.092, 100, -0.5, 1.871, 0.4166, 30457.20662, -1.297, 12, -0.1, 1.753, 2.0582, -8886.0057, -3.38, -47, 0.2, 1.437, 2.386, -695.87607, 0.59, 7, 0, 1.373, 3.026, -209.54947, 4.33, 51, -0.2, 1.262, 5.94, 16728.37052, 1.17, 28, -0.1, 1.224, 6.172, 6656.74859, -4.04, -41, 0.2, 1.187, 5.873, 6099.43431, -5.89, -63, 0.3, 1.177, 1.014, 31571.83518, 2.41, 56, -0.3, 1.162, 3.84, 9585.29534, 1.47, 25, -0.1, 1.143, 5.639, 8364.73984, -2.18, -19, 0.1, 1.078, 1.229, 70.98768, -1.88, -22, 0.1, 1.059, 3.326, 40528.82856, 3.91, 81, -0.4, 0.99, 5.013, 40738.37803, -0.42, 30, -0.2, 0.948, 5.687, -17772.01141, -6.75, -94, 0.5, 0.876, 0.298, -0.35232, 0, 0, 0, 0.822, 2.994, 393.02097, 0, 0, 0, 0.788, 1.836, 8326.39022, 3.05, 50, -0.2, 0.752, 4.985, 22614.8418, 0.91, 31, -0.2, 0.74, 2.875, 8330.99262, 0, 0, 0, 0.669, 0.744, -24357.77232, -4.6, -75, 0.4, 0.644, 1.314, 8393.12577, -2.18, -19, 0.1, 0.639, 5.888, 575.33849, 0, 0, 0, 0.635, 1.116, 23385.11911, -2.87, -13, 0, 0.584, 5.197, 24428.75999, 2.71, 53, -0.3, 0.583, 3.513, -9095.55517, 0.95, 4, 0, 0.572, 6.059, 29970.88002, -5.03, -32, 0.1, 0.565, 2.96, 0.32863, 1.52, 25, -0.1, 0.561, 4.001, -17981.56087, -2.43, -43, 0.2, 0.557, 0.529, 7143.07519, -0.3, 3, 0, 0.546, 2.311, 25614.37623, 4.54, 75, -0.4, 0.536, 4.229, 15752.30376, -4.99, -45, 0.2, 0.493, 3.316, -8294.9344, -1.83, -29, 0.1, 0.491, 1.744, 8362.4485, 1.21, 21, -0.1, 0.478, 1.803, -10071.6219, -5.2, -69, 0.3, 0.454, 0.857, 15333.2048, 3.66, 57, -0.3, 0.445, 2.071, 8311.7707, -2.18, -19, 0.1, 0.426, 0.345, 23452.6932, -3.44, -20, 0.1, 0.42, 4.941, 33733.8646, -2.56, -2, 0, 0.413, 1.642, 17495.2343, -1.31, -1, 0, 0.404, 1.458, 23314.1314, -0.99, 9, -0.1, 0.395, 2.132, 38299.5714, -3.51, -6, 0, 0.382, 2.7, 31781.3846, -1.92, 5, 0, 0.375, 4.827, 6376.2114, 2.17, 32, -0.2, 0.361, 3.867, 16833.1753, -0.97, 3, 0, 0.358, 5.044, 15056.4277, -4.4, -38, 0.2, 0.35, 5.157, -8257.7037, -3.4, -47, 0.2, 0.344, 4.233, 157.7344, 0, 0, 0, 0.34, 2.672, 13657.8484, -0.58, 6, 0, 0.329, 5.61, 41853.0066, 3.29, 74, -0.4, 0.325, 5.895, -39.8149, 0, 0, 0, 0.309, 4.387, 21500.2132, -2.79, -13, 0.1, 0.302, 1.278, 786.0419, 0, 0, 0, 0.302, 5.341, -24567.3218, -0.27, -24, 0.1, 0.301, 1.045, 5889.8848, -1.57, -12, 0, 0.294, 4.201, -2371.2325, -3.65, -44, 0.2, 0.293, 3.704, 21642.1886, -6.55, -57, 0.2, 0.29, 4.069, 32828.4391, 2.36, 56, -0.3, 0.289, 3.472, 31713.8105, -1.35, 12, -0.1, 0.285, 5.407, -33.7814, 0.31, 4, 0, 0.283, 5.998, -16.9207, -3.71, -44, 0.2, 0.283, 2.772, 38785.898, 0.23, 37, -0.2, 0.274, 5.343, 15613.742, -2.54, -16, 0.1, 0.263, 3.997, 25823.9257, 0.22, 24, -0.1, 0.254, 0.6, 24638.3095, -1.61, 2, 0, 0.253, 1.344, 6447.1991, 0.29, 10, -0.1, 0.25, 0.887, 141.9754, -3.76, -44, 0.2, 0.247, 0.317, 5329.157, -2.1, -19, 0.1, 0.245, 0.141, 36.0484, -3.71, -44, 0.2, 0.231, 2.287, 14357.1381, -2.49, -16, 0.1, 0.227, 5.158, 2.6298, 0, 0, 0, 0.219, 5.085, 47742.8914, 1.72, 63, -0.3, 0.211, 2.145, 6638.7244, -2.18, -19, 0.1, 0.201, 4.415, 39623.7495, -4.13, -14, 0, 0.194, 2.091, 588.4927, 0, 0, 0, 0.193, 3.057, -15400.7789, -3.1, -50, 0, 0.186, 5.598, 16799.3582, -0.72, 6, 0, 0.185, 3.886, 1150.677, 0, 0, 0, 0.183, 1.619, 7178.0144, 1.52, 25, 0, 0.181, 2.635, 8328.3391, 1.52, 25, 0, 0.181, 2.077, 8329.0437, 1.52, 25, 0, 0.179, 3.215, -9652.8694, -0.9, -18, 0, 0.176, 1.716, -8815.018, -5.26, -69, 0, 0.175, 5.673, 550.7553, 0, 0, 0, 0.17, 2.06, 31295.058, -5.6, -39, 0, 0.167, 1.239, 7211.7617, -0.7, 6, 0, 0.165, 4.499, 14967.4158, -0.7, 6, 0, 0.164, 3.595, 15540.4531, 0.9, 31, 0, 0.164, 4.237, 522.3694, 0, 0, 0, 0.163, 4.633, 15545.0555, -2.2, -19, 0, 0.161, 0.478, 6428.0209, -2.2, -19, 0, 0.158, 2.03, 13171.5218, -4.3, -38, 0, 0.157, 2.28, 7216.3641, -3.7, -44, 0, 0.154, 5.65, 7935.6705, 1.5, 25, 0, 0.152, 0.46, 29828.9047, -1.3, 12, 0, 0.151, 1.19, -0.7113, 0, 0, 0, 0.15, 1.42, 23942.4334, -1, 9, 0, 0.144, 2.75, 7753.3529, 1.5, 25, 0, 0.137, 2.08, 7213.7105, -2.2, -19, 0, 0.137, 1.44, 7214.4152, -2.2, -19, 0, 0.136, 4.46, -1185.6162, -1.8, -22, 0, 0.136, 3.03, 8000.1048, -2.2, -19, 0, 0.134, 2.83, 14756.7124, -0.7, 6, 0, 0.131, 5.05, 6821.0419, -2.2, -19, 0, 0.128, 5.99, -17214.6971, -4.9, -72, 0, 0.127, 5.35, 8721.7124, 1.5, 25, 0, 0.126, 4.49, 46628.2629, -2, 19, 0, 0.125, 5.94, 7149.6285, 1.5, 25, 0, 0.124, 1.09, 49067.0695, 1.1, 55, 0, 0.121, 2.88, 15471.7666, 1.2, 28, 0, 0.111, 3.92, 41643.4571, 7.6, 125, -1, 0.11, 1.96, 8904.0299, 1.5, 25, 0, 0.106, 3.3, -18.0489, -2.2, -19, 0, 0.105, 2.3, -4.931, 1.5, 25, 0, 0.104, 2.22, -6.559, -1.9, -22, 0, 0.101, 1.44, 1884.9059, -0.1, 0, 0, 0.1, 5.92, 5471.1324, -5.9, -63, 0, 0.099, 1.12, 15149.7333, -0.7, 6, 0, 0.096, 4.73, 15508.9972, -0.4, 10, 0, 0.095, 5.18, 7230.9835, 1.5, 25, 0, 0.093, 3.37, 39900.5266, 3.9, 81, 0, 0.092, 2.01, 25057.0619, 2.7, 53, 0, 0.092, 1.21, -79.6298, 0, 0, 0, 0.092, 1.65, -26310.2523, -4, -68, 0, 0.091, 1.01, 42062.5561, -1, 23, 0, 0.09, 6.1, 29342.5781, -5, -32, 0, 0.09, 4.43, 15542.402, -0.7, 6, 0, 0.09, 3.8, 15543.1066, -0.7, 6, 0, 0.089, 4.15, 6063.3859, -2.2, -19, 0, 0.086, 4.03, 52.9691, 0, 0, 0, 0.085, 0.49, 47952.4409, -2.6, 11, 0, 0.085, 1.6, 7632.8154, 2.1, 32, 0, 0.084, 0.22, 14392.0773, -0.7, 6, 0, 0.083, 6.22, 6028.4466, -4, -41, 0, 0.083, 0.63, -7909.9389, 2.8, 26, 0, 0.083, 5.2, -77.5523, 0, 0, 0, 0.082, 2.74, 8786.1467, -2.2, -19, 0, 0.08, 2.43, 9166.5428, -2.8, -26, 0, 0.08, 3.7, -25405.1732, 4.1, 27, 0, 0.078, 5.68, 48857.52, 5.4, 106, -1, 0.077, 1.85, 8315.5735, -2.2, -19, 0, 0.075, 5.46, -18191.1103, 1.9, 8, 0, 0.075, 1.41, -16238.6304, 1.3, 1, 0, 0.074, 5.06, 40110.0761, -0.4, 30, 0, 0.072, 2.1, 64.4343, -3.7, -44, 0, 0.071, 2.17, 37671.2695, -3.5, -6, 0, 0.069, 1.71, 16693.4313, -0.7, 6, 0, 0.069, 3.33, -26100.7028, -8.3, -119, 1, 0.068, 1.09, 8329.4028, 1.5, 25, 0, 0.068, 3.62, 8327.9801, 1.5, 25, 0, 0.068, 2.41, 16833.1509, -1, 3, 0, 0.067, 3.4, 24709.2971, -3.5, -20, 0, 0.067, 1.65, 8346.7156, -0.3, 3, 0, 0.066, 2.61, 22547.2677, 1.5, 39, 0, 0.066, 3.5, 15576.5113, -1, 3, 0, 0.065, 5.76, 33037.9886, -2, 5, 0, 0.065, 4.58, 8322.1325, -0.3, 3, 0, 0.065, 6.2, 17913.9868, 3, 50, 0, 0.065, 1.5, 22685.8295, -1, 9, 0, 0.065, 2.37, 7180.3058, -1.9, -15, 0, 0.064, 1.06, 30943.5332, 2.4, 56, 0, 0.064, 1.89, 8288.8765, 1.5, 25, 0, 0.064, 4.7, 6.0335, 0.3, 4, 0, 0.063, 2.83, 8368.5063, 1.5, 25, 0, 0.063, 5.66, -2580.7819, 0.7, 7, 0, 0.062, 3.78, 7056.3285, -2.2, -19, 0, 0.061, 1.49, 8294.91, 1.8, 29, 0, 0.061, 0.12, -10281.1714, -0.9, -18, 0, 0.061, 3.06, -8362.4729, -1.2, -21, 0, 0.061, 4.43, 8170.9571, 1.5, 25, 0, 0.059, 5.78, -13.1179, -3.7, -44, 0, 0.059, 5.97, 6625.5702, -2.2, -19, 0, 0.058, 5.01, -0.508, -0.3, 0, 0, 0.058, 2.73, 7161.0938, -2.2, -19, 0, 0.057, 0.19, 7214.0629, -2.2, -19, 0, 0.057, 4, 22199.5029, -4.7, -35, 0, 0.057, 5.38, 8119.142, 5.8, 76, 0, 0.056, 1.07, 7542.6495, 1.5, 25, 0, 0.056, 0.28, 8486.4258, 1.5, 25, 0, 0.054, 4.19, 16655.0816, 4.6, 75, 0, 0.053, 0.72, 7267.032, -2.2, -19, 0, 0.053, 3.12, 12.6192, 0.6, 7, 0, 0.052, 2.99, -32896.013, -1.8, -49, 0, 0.052, 3.46, 1097.708, 0, 0, 0, 0.051, 5.37, -6443.786, -1.6, -25, 0, 0.051, 1.35, 7789.401, -2.2, -19, 0, 0.051, 5.83, 40042.502, 0.2, 38, 0, 0.051, 3.63, 9114.733, 1.5, 25, 0, 0.05, 1.51, 8504.484, -2.5, -22, 0, 0.05, 5.23, 16659.684, 1.5, 25, 0, 0.05, 1.15, 7247.82, -2.5, -23, 0, 0.047, 0.25, -1290.421, 0.3, 0, 0, 0.047, 4.67, -32686.464, -6.1, -100, 0, 0.047, 3.49, 548.678, 0, 0, 0, 0.047, 2.37, 6663.308, -2.2, -19, 0, 0.046, 0.98, 1572.084, 0, 0, 0, 0.046, 2.04, 14954.262, -0.7, 6, 0, 0.046, 3.72, 6691.693, -2.2, -19, 0, 0.045, 6.19, -235.287, 0, 0, 0, 0.044, 2.96, 32967.001, -0.1, 27, 0, 0.044, 3.82, -1671.943, -5.6, -66, 0, 0.043, 5.82, 1179.063, 0, 0, 0, 0.043, 0.07, 34152.617, 1.7, 49, 0, 0.043, 3.71, 6514.773, -0.3, 0, 0, 0.043, 5.62, 15.732, -2.5, -23, 0, 0.043, 5.8, 8351.233, -2.2, -19, 0, 0.042, 0.27, 7740.199, 1.5, 25, 0, 0.042, 6.14, 15385.02, -0.7, 6, 0, 0.042, 6.13, 7285.051, -4.1, -41, 0, 0.041, 1.27, 32757.451, 4.2, 78, 0, 0.041, 4.46, 8275.722, 1.5, 25, 0, 0.04, 0.23, 8381.661, 1.5, 25, 0, 0.04, 5.87, -766.864, 2.5, 29, 0, 0.04, 1.66, 254.431, 0, 0, 0, 0.04, 0.4, 9027.981, -0.4, 0, 0, 0.04, 2.96, 7777.936, 1.5, 25, 0, 0.039, 4.67, 33943.068, 6.1, 100, 0, 0.039, 3.52, 8326.062, 1.5, 25, 0, 0.039, 3.75, 21013.887, -6.5, -57, 0, 0.039, 5.6, 606.978, 0, 0, 0, 0.039, 1.19, 8331.321, 1.5, 25, 0, 0.039, 2.84, 7211.433, -2.2, -19, 0, 0.038, 0.67, 7216.693, -2.2, -19, 0, 0.038, 6.22, 25161.867, 0.6, 28, 0, 0.038, 4.4, 7806.322, 1.5, 25, 0, 0.038, 4.16, 9179.168, -2.2, -19, 0, 0.037, 4.73, 14991.999, -0.7, 6, 0, 0.036, 0.35, 67.514, -0.6, -7, 0, 0.036, 3.7, 25266.611, -1.6, 0, 0, 0.036, 5.39, 16328.796, -0.7, 6, 0, 0.035, 1.44, 7174.248, -2.2, -19, 0, 0.035, 5, 15684.73, -4.4, -38, 0, 0.035, 0.39, -15.419, -2.2, -19, 0, 0.035, 6.07, 15020.385, -0.7, 6, 0, 0.034, 6.01, 7371.797, -2.2, -19, 0, 0.034, 0.96, -16623.626, -3.4, -54, 0, 0.033, 6.24, 9479.368, 1.5, 25, 0, 0.033, 3.21, 23661.896, 5.2, 82, 0, 0.033, 4.06, 8311.418, -2.2, -19, 0, 0.033, 2.4, 1965.105, 0, 0, 0, 0.033, 5.17, 15489.785, -0.7, 6, 0, 0.033, 5.03, 21986.54, 0.9, 31, 0, 0.033, 4.1, 16691.14, 2.7, 46, 0, 0.033, 5.13, 47114.589, 1.7, 63, 0, 0.033, 4.45, 8917.184, 1.5, 25, 0, 0.033, 4.23, 2.078, 0, 0, 0, 0.032, 2.33, 75.251, 1.5, 25, 0, 0.032, 2.1, 7253.878, -2.2, -19, 0, 0.032, 3.11, -0.224, 1.5, 25, 0, 0.032, 4.43, 16640.462, -0.7, 6, 0, 0.032, 5.68, 8328.363, 0, 0, 0, 0.031, 5.32, 8329.02, 3, 50, 0, 0.031, 3.7, 16118.093, -0.7, 6, 0, 0.03, 3.67, 16721.817, -0.7, 6, 0, 0.03, 5.27, -1881.492, -1.2, -15, 0, 0.03, 5.72, 8157.839, -2.2, -19, 0, 0.029, 5.73, -18400.313, -6.7, -94, 0, 0.029, 2.76, 16, -2.2, -19, 0, 0.029, 1.75, 8879.447, 1.5, 25, 0, 0.029, 0.32, 8851.061, 1.5, 25, 0, 0.029, 0.9, 14704.903, 3.7, 57, 0, 0.028, 2.9, 15595.723, -0.7, 6, 0, 0.028, 5.88, 16864.631, 0.2, 24, 0, 0.028, 0.63, 16869.234, -2.8, -26, 0, 0.028, 4.04, -18609.863, -2.4, -43, 0, 0.027, 5.83, 6727.736, -5.9, -63, 0, 0.027, 6.12, 418.752, 4.3, 51, 0, 0.027, 0.14, 41157.131, 3.9, 81, 0, 0.026, 3.8, 15.542, 0, 0, 0, 0.026, 1.68, 50181.698, 4.8, 99, -1, 0.026, 0.32, 315.469, 0, 0, 0, 0.025, 5.67, 19.188, 0.3, 0, 0, 0.025, 3.16, 62.133, -2.2, -19, 0, 0.025, 3.76, 15502.939, -0.7, 6, 0, 0.025, 4.53, 45999.961, -2, 19, 0, 0.024, 3.21, 837.851, -4.4, -51, 0, 0.024, 2.82, 38157.596, 0.3, 37, 0, 0.024, 5.21, 15540.124, -0.7, 6, 0, 0.024, 0.26, 14218.576, 0, 13, 0, 0.024, 3.01, 15545.384, -0.7, 6, 0, 0.024, 1.16, -17424.247, -0.6, -21, 0, 0.023, 2.34, -67.574, 0.6, 7, 0, 0.023, 2.44, 18.024, -1.9, -22, 0, 0.023, 3.7, 469.4, 0, 0, 0, 0.023, 0.72, 7136.511, -2.2, -19, 0, 0.023, 4.5, 15582.569, -0.7, 6, 0, 0.023, 2.8, -16586.395, -4.9, -72, 0, 0.023, 1.51, 80.182, 0, 0, 0, 0.023, 1.09, 5261.583, -1.5, -12, 0, 0.023, 0.56, 54956.954, -0.5, 44, 0, 0.023, 4.01, 8550.86, -2.2, -19, 0, 0.023, 4.46, 38995.448, -4.1, -14, 0, 0.023, 3.82, 2358.126, 0, 0, 0, 0.022, 3.77, 32271.125, 0.5, 34, 0, 0.022, 0.82, 15935.775, -0.7, 6, 0, 0.022, 1.07, 24013.421, -2.9, -13, 0, 0.022, 0.4, 8940.078, -2.2, -19, 0, 0.022, 2.06, 15700.489, -0.7, 6, 0, 0.022, 4.27, 15124.002, -5, -45, 0, 0.021, 1.16, 56071.583, 3.2, 88, 0, 0.021, 5.58, 9572.189, -2.2, -19, 0, 0.02, 1.7, -17.273, -3.7, -44, 0, 0.02, 3.05, 214.617, 0, 0, 0, 0.02, 4.41, 8391.048, -2.2, -19, 0, 0.02, 5.95, 23869.145, 2.4, 56, 0, 0.02, 0.42, 40947.927, -4.7, -21, 0, 0.019, 1.39, 5818.897, 0.3, 10, 0, 0.019, 0.71, 23873.747, -0.7, 6, 0, 0.019, 2.81, 7291.615, -2.2, -19, 0, 0.019, 5.09, 8428.018, -2.2, -19, 0, 0.019, 4.14, 6518.187, -1.6, -12, 0, 0.019, 3.85, 21.33, 0, 0, 0, 0.018, 0.66, 14445.046, -0.7, 6, 0, 0.018, 1.65, 0.966, -4, -48, 0, 0.018, 5.64, -17143.709, -6.8, -94, 0, 0.018, 6.01, 7736.432, -2.2, -19, 0, 0.018, 2.74, 31153.083, -1.9, 5, 0, 0.018, 4.58, 6116.355, -2.2, -19, 0, 0.018, 2.28, 46.401, 0.3, 0, 0, 0.018, 3.8, 10213.597, 1.4, 25, 0, 0.018, 2.84, 56281.132, -1.1, 36, 0, 0.018, 3.53, 8249.062, 1.5, 25, 0, 0.017, 4.43, 20871.911, -3, -13, 0, 0.017, 4.44, 627.596, 0, 0, 0, 0.017, 1.85, 628.308, 0, 0, 0, 0.017, 1.19, 8408.321, 2, 25, 0, 0.017, 1.95, 7214.056, -2, -19, 0, 0.017, 1.57, 7214.07, -2, -19, 0, 0.017, 1.65, 13870.811, -6, -60, 0, 0.017, 0.3, 22.542, -4, -44, 0, 0.017, 2.62, -119.445, 0, 0, 0, 0.016, 4.87, 5747.909, 2, 32, 0, 0.016, 4.45, 14339.108, -1, 6, 0, 0.016, 1.83, 41366.68, 0, 30, 0, 0.016, 4.53, 16309.618, -3, -23, 0, 0.016, 2.54, 15542.754, -1, 6, 0, 0.016, 6.05, 1203.646, 0, 0, 0, 0.015, 5.2, 2751.147, 0, 0, 0, 0.015, 1.8, -10699.924, -5, -69, 0, 0.015, 0.4, 22824.391, -3, -20, 0, 0.015, 2.1, 30666.756, -6, -39, 0, 0.015, 2.1, 6010.417, -2, -19, 0, 0.015, 0.7, -23729.47, -5, -75, 0, 0.015, 1.4, 14363.691, -1, 6, 0, 0.015, 5.8, 16900.689, -2, 0, 0, 0.015, 5.2, 23800.458, 3, 53, 0, 0.015, 5.3, 6035, -2, -19, 0, 0.015, 1.2, 8251.139, 2, 25, 0, 0.015, 3.6, -8.86, 0, 0, 0, 0.015, 0.8, 882.739, 0, 0, 0, 0.015, 3, 1021.329, 0, 0, 0, 0.015, 0.6, 23296.107, 1, 31, 0, 0.014, 5.4, 7227.181, 2, 25, 0, 0.014, 0.1, 7213.352, -2, -19, 0, 0.014, 4, 15506.706, 3, 50, 0, 0.014, 3.4, 7214.774, -2, -19, 0, 0.014, 4.6, 6665.385, -2, -19, 0, 0.014, 0.1, -8.636, -2, -22, 0, 0.014, 3.1, 15465.202, -1, 6, 0, 0.014, 4.9, 508.863, 0, 0, 0, 0.014, 3.5, 8406.244, 2, 25, 0, 0.014, 1.3, 13313.497, -8, -82, 0, 0.014, 2.8, 49276.619, -3, 0, 0, 0.014, 0.1, 30528.194, -3, -10, 0, 0.013, 1.7, 25128.05, 1, 31, 0, 0.013, 2.9, 14128.405, -1, 6, 0, 0.013, 3.4, 57395.761, 3, 80, 0, 0.013, 2.7, 13029.546, -1, 6, 0, 0.013, 3.9, 7802.556, -2, -19, 0, 0.013, 1.6, 8258.802, -2, -19, 0, 0.013, 2.2, 8417.709, -2, -19, 0, 0.013, 0.7, 9965.21, -2, -19, 0, 0.013, 3.4, 50391.247, 0, 48, 0, 0.013, 3, 7134.433, -2, -19, 0, 0.013, 2.9, 30599.182, -5, -31, 0, 0.013, 3.6, -9723.857, 1, 0, 0, 0.013, 4.8, 7607.084, -2, -19, 0, 0.012, 0.8, 23837.689, 1, 35, 0, 0.012, 3.6, 4.409, -4, -44, 0, 0.012, 5, 16657.031, 3, 50, 0, 0.012, 4.4, 16657.735, 3, 50, 0, 0.012, 1.1, 15578.803, -4, -38, 0, 0.012, 6, -11.49, 0, 0, 0, 0.012, 1.9, 8164.398, 0, 0, 0, 0.012, 2.4, 31852.372, -4, -17, 0, 0.012, 2.4, 6607.085, -2, -19, 0, 0.012, 4.2, 8359.87, 0, 0, 0, 0.012, 0.5, 5799.713, -2, -19, 0, 0.012, 2.7, 7220.622, 0, 0, 0, 0.012, 4.3, -139.72, 0, 0, 0, 0.012, 2.3, 13728.836, -2, -16, 0, 0.011, 3.6, 14912.146, 1, 31, 0, 0.011, 4.7, 14916.748, -2, -19, 0],
    [1.6768, 4.66926, 628.301955, -0.0266, 0.1, -5e-3, 0.51642, 3.3721, 6585.76091, -2.158, -18.9, 0.09, 0.41383, 5.7277, 14914.452335, -0.635, 6.2, -0.04, 0.37115, 3.9695, 7700.389469, 1.55, 25, -0.12, 0.2756, 0.7416, 8956.99338, 1.496, 25.1, -0.13, 0.24599, 4.2253, -2.3012, 1.523, 25.1, -0.12, 0.07118, 0.1443, 7842.36482, -2.211, -19, 0.08, 0.06128, 2.4998, 16171.05625, -0.688, 6, 0, 0.04516, 0.443, 8399.6791, -0.36, 3, 0, 0.04048, 5.771, 14286.15038, -0.61, 6, 0, 0.03747, 4.626, 1256.60391, -0.05, 0, 0, 0.03707, 3.415, 5957.45895, -2.13, -19, 0.1, 0.03649, 1.8, 23243.14376, 0.89, 31, -0.2, 0.02438, 0.042, 16029.08089, 3.07, 50, -0.2, 0.02165, 1.017, -1742.93051, -3.68, -44, 0.2, 0.01923, 3.097, 17285.6848, 3.02, 50, -0.3, 0.01692, 1.28, 0.3286, 1.52, 25, -0.1, 0.01361, 0.298, 8326.3902, 3.05, 50, -0.2, 0.01293, 4.013, 7072.0875, 1.58, 25, -0.1, 0.01276, 4.413, 8330.9926, 0, 0, 0, 0.0127, 0.101, 8470.6668, -2.24, -19, 0.1, 0.01097, 1.203, 22128.5152, -2.82, -13, 0, 0.01088, 2.545, 15542.7543, -0.66, 6, 0, 835e-5, 0.19, 7214.0629, -2.18, -19, 0.1, 734e-5, 4.855, 24499.7477, 0.83, 31, -0.2, 686e-5, 5.13, 13799.8238, -4.34, -38, 0.2, 631e-5, 0.93, -486.3266, -3.73, -44, 0, 585e-5, 0.699, 9585.2953, 1.5, 25, 0, 566e-5, 4.073, 8328.3391, 1.5, 25, 0, 566e-5, 0.638, 8329.0437, 1.5, 25, 0, 539e-5, 2.472, -1952.48, 0.6, 7, 0, 509e-5, 2.88, -0.7113, 0, 0, 0, 469e-5, 3.56, 30457.2066, -1.3, 12, 0, 387e-5, 0.78, -0.3523, 0, 0, 0, 378e-5, 1.84, 22614.8418, 0.9, 31, 0, 362e-5, 5.53, -695.8761, 0.6, 7, 0, 317e-5, 2.8, 16728.3705, 1.2, 28, 0, 303e-5, 6.07, 157.7344, 0, 0, 0, 3e-3, 2.53, 33.757, -0.3, -4, 0, 295e-5, 4.16, 31571.8352, 2.4, 56, 0, 289e-5, 5.98, 7211.7617, -0.7, 6, 0, 285e-5, 2.06, 15540.4531, 0.9, 31, 0, 283e-5, 2.65, 2.6298, 0, 0, 0, 282e-5, 6.17, 15545.0555, -2.2, -19, 0, 278e-5, 1.23, -39.8149, 0, 0, 0, 272e-5, 3.82, 7216.3641, -3.7, -44, 0, 27e-4, 4.37, 70.9877, -1.9, -22, 0, 256e-5, 5.81, 13657.8484, -0.6, 6, 0, 244e-5, 5.64, -0.2237, 1.5, 25, 0, 24e-4, 2.96, 8311.7707, -2.2, -19, 0, 239e-5, 0.87, -33.7814, 0.3, 4, 0, 216e-5, 2.31, 15.9995, -2.2, -19, 0, 186e-5, 3.46, 5329.157, -2.1, -19, 0, 169e-5, 2.4, 24357.772, 4.6, 75, 0, 161e-5, 5.8, 8329.403, 1.5, 25, 0, 161e-5, 5.2, 8327.98, 1.5, 25, 0, 16e-4, 4.26, 23385.119, -2.9, -13, 0, 156e-5, 1.26, 550.755, 0, 0, 0, 155e-5, 1.25, 21500.213, -2.8, -13, 0, 152e-5, 0.6, -16.921, -3.7, -44, 0, 15e-4, 2.71, -79.63, 0, 0, 0, 15e-4, 5.29, 15.542, 0, 0, 0, 148e-5, 1.06, -2371.232, -3.7, -44, 0, 141e-5, 0.77, 8328.691, 1.5, 25, 0, 141e-5, 3.67, 7143.075, -0.3, 0, 0, 138e-5, 5.45, 25614.376, 4.5, 75, 0, 129e-5, 4.9, 23871.446, 0.9, 31, 0, 126e-5, 4.03, 141.975, -3.8, -44, 0, 124e-5, 6.01, 522.369, 0, 0, 0, 12e-4, 4.94, -10071.622, -5.2, -69, 0, 118e-5, 5.07, -15.419, -2.2, -19, 0, 107e-5, 3.49, 23452.693, -3.4, -20, 0, 104e-5, 4.78, 17495.234, -1.3, 0, 0, 103e-5, 1.44, -18.049, -2.2, -19, 0, 102e-5, 5.63, 15542.402, -0.7, 6, 0, 102e-5, 2.59, 15543.107, -0.7, 6, 0, 1e-3, 4.11, -6.559, -1.9, -22, 0, 97e-5, 0.08, 15400.779, 3.1, 50, 0, 96e-5, 5.84, 31781.385, -1.9, 5, 0, 94e-5, 1.08, 8328.363, 0, 0, 0, 94e-5, 2.46, 16799.358, -0.7, 6, 0, 94e-5, 1.69, 6376.211, 2.2, 32, 0, 93e-5, 3.64, 8329.02, 3, 50, 0, 93e-5, 2.65, 16655.082, 4.6, 75, 0, 9e-4, 1.9, 15056.428, -4.4, -38, 0, 89e-5, 1.59, 52.969, 0, 0, 0, 88e-5, 2.02, -8257.704, -3.4, -47, 0, 88e-5, 3.02, 7213.711, -2.2, -19, 0, 87e-5, 0.5, 7214.415, -2.2, -19, 0, 87e-5, 0.49, 16659.684, 1.5, 25, 0, 82e-5, 5.64, -4.931, 1.5, 25, 0, 79e-5, 5.17, 13171.522, -4.3, -38, 0, 76e-5, 3.6, 29828.905, -1.3, 12, 0, 76e-5, 4.08, 24567.322, 0.3, 24, 0, 76e-5, 4.58, 1884.906, -0.1, 0, 0, 73e-5, 0.33, 31713.811, -1.4, 12, 0, 73e-5, 0.93, 32828.439, 2.4, 56, 0, 71e-5, 5.91, 38785.898, 0.2, 37, 0, 69e-5, 2.2, 15613.742, -2.5, -16, 0, 66e-5, 3.87, 15.732, -2.5, -23, 0, 66e-5, 0.86, 25823.926, 0.2, 24, 0, 65e-5, 2.52, 8170.957, 1.5, 25, 0, 63e-5, 0.18, 8322.132, -0.3, 0, 0, 6e-4, 5.84, 8326.062, 1.5, 25, 0, 6e-4, 5.15, 8331.321, 1.5, 25, 0, 6e-4, 2.18, 8486.426, 1.5, 25, 0, 58e-5, 2.3, -1.731, -4, -44, 0, 58e-5, 5.43, 14357.138, -2, -16, 0, 57e-5, 3.09, 8294.91, 2, 29, 0, 57e-5, 4.67, -8362.473, -1, -21, 0, 56e-5, 4.15, 16833.151, -1, 0, 0, 54e-5, 1.93, 7056.329, -2, -19, 0, 54e-5, 5.27, 8315.574, -2, -19, 0, 52e-5, 5.6, 8311.418, -2, -19, 0, 52e-5, 2.7, -77.552, 0, 0, 0, 51e-5, 4.3, 7230.984, 2, 25, 0, 5e-4, 0.4, -0.508, 0, 0, 0, 49e-5, 5.4, 7211.433, -2, -19, 0, 49e-5, 4.4, 7216.693, -2, -19, 0, 49e-5, 4.3, 16864.631, 0, 24, 0, 49e-5, 2.2, 16869.234, -3, -26, 0, 47e-5, 6.1, 627.596, 0, 0, 0, 47e-5, 5, 12.619, 1, 7, 0, 45e-5, 4.9, -8815.018, -5, -69, 0, 44e-5, 1.6, 62.133, -2, -19, 0, 42e-5, 2.9, -13.118, -4, -44, 0, 42e-5, 4.1, -119.445, 0, 0, 0, 41e-5, 4.3, 22756.817, -3, -13, 0, 41e-5, 3.6, 8288.877, 2, 25, 0, 4e-4, 0.5, 6663.308, -2, -19, 0, 4e-4, 1.1, 8368.506, 2, 25, 0, 39e-5, 4.1, 6443.786, 2, 25, 0, 39e-5, 3.1, 16657.383, 3, 50, 0, 38e-5, 0.1, 16657.031, 3, 50, 0, 38e-5, 3, 16657.735, 3, 50, 0, 38e-5, 4.6, 23942.433, -1, 9, 0, 37e-5, 4.3, 15385.02, -1, 6, 0, 37e-5, 5, 548.678, 0, 0, 0, 36e-5, 1.8, 7213.352, -2, -19, 0, 36e-5, 1.7, 7214.774, -2, -19, 0, 35e-5, 1.1, 7777.936, 2, 25, 0, 35e-5, 1.6, -8.86, 0, 0, 0, 35e-5, 4.4, 23869.145, 2, 56, 0, 35e-5, 2, 6691.693, -2, -19, 0, 34e-5, 1.3, -1185.616, -2, -22, 0, 34e-5, 2.2, 23873.747, -1, 6, 0, 33e-5, 2, -235.287, 0, 0, 0, 33e-5, 3.1, 17913.987, 3, 50, 0, 33e-5, 1, 8351.233, -2, -19, 0],
    [487e-5, 4.6693, 628.30196, -0.027, 0, -0.01, 228e-5, 2.6746, -2.3012, 1.523, 25, -0.12, 15e-4, 3.372, 6585.76091, -2.16, -19, 0.1, 12e-4, 5.728, 14914.45233, -0.64, 6, 0, 108e-5, 3.969, 7700.38947, 1.55, 25, -0.1, 8e-4, 0.742, 8956.99338, 1.5, 25, -0.1, 254e-6, 6.002, 0.3286, 1.52, 25, -0.1, 21e-5, 0.144, 7842.3648, -2.21, -19, 0, 18e-5, 2.5, 16171.0562, -0.7, 6, 0, 13e-5, 0.44, 8399.6791, -0.4, 3, 0, 126e-6, 5.03, 8326.3902, 3, 50, 0, 12e-5, 5.77, 14286.1504, -0.6, 6, 0, 118e-6, 5.96, 8330.9926, 0, 0, 0, 11e-5, 1.8, 23243.1438, 0.9, 31, 0, 11e-5, 3.42, 5957.459, -2.1, -19, 0, 11e-5, 4.63, 1256.6039, -0.1, 0, 0, 99e-6, 4.7, -0.7113, 0, 0, 0, 7e-5, 0.04, 16029.0809, 3.1, 50, 0, 7e-5, 5.14, 8328.3391, 1.5, 25, 0, 7e-5, 5.85, 8329.0437, 1.5, 25, 0, 6e-5, 1.02, -1742.9305, -3.7, -44, 0, 6e-5, 3.1, 17285.6848, 3, 50, 0, 54e-6, 5.69, -0.352, 0, 0, 0, 43e-6, 0.52, 15.542, 0, 0, 0, 41e-6, 2.03, 2.63, 0, 0, 0, 4e-5, 0.1, 8470.667, -2.2, -19, 0, 4e-5, 4.01, 7072.088, 1.6, 25, 0, 36e-6, 2.93, -8.86, -0.3, 0, 0, 3e-5, 1.2, 22128.515, -2.8, -13, 0, 3e-5, 2.54, 15542.754, -0.7, 6, 0, 27e-6, 4.43, 7211.762, -0.7, 6, 0, 26e-6, 0.51, 15540.453, 0.9, 31, 0, 26e-6, 1.44, 15545.055, -2.2, -19, 0, 25e-6, 5.37, 7216.364, -3.7, -44, 0],
    [12e-6, 1.041, -2.3012, 1.52, 25, -0.1, 17e-7, 0.31, -0.711, 0, 0, 0]
  ];
  ShouXingUtil.QI_KB = [
    1640650479938e-6,
    15.218425,
    1642476703182e-6,
    15.21874996,
    1683430515601e-6,
    15.218750011,
    1752157640664e-6,
    15.218749978,
    1807675003759e-6,
    15.218620279,
    1883627765182e-6,
    15.218612292,
    19073691281e-4,
    15.218449176,
    1936603140413e-6,
    15.218425,
    193914552418e-5,
    15.218466998,
    19471807983e-4,
    15.218524844,
    1964362041824e-6,
    15.218533526,
    1987372340971e-6,
    15.218513908,
    1999653819126e-6,
    15.218530782,
    2007445469786e-6,
    15.218535181,
    2021324917146e-6,
    15.218526248,
    2047257232342e-6,
    15.218519654,
    2070282898213e-6,
    15.218425,
    207320487285e-5,
    15.218515221,
    2080144500926e-6,
    15.218530782,
    2086703688963e-6,
    15.218523776,
    2110033182763e-6,
    15.218425,
    2111190300888e-6,
    15.218425,
    2113731271005e-6,
    15.218515671,
    2120670840263e-6,
    15.218425,
    2123973309063e-6,
    15.218425,
    2125068997336e-6,
    15.218477932,
    2136026312633e-6,
    15.218472436,
    2156099495538e-6,
    15.218425,
    2159021324663e-6,
    15.218425,
    2162308575254e-6,
    15.218461742,
    2178485706538e-6,
    15.218425,
    2178759662849e-6,
    15.218445786,
    21853340208e-4,
    15.218425,
    2187525481425e-6,
    15.218425,
    2188621191481e-6,
    15.218437494,
    232214776e-2
  ];
  ShouXingUtil.QB = _ShouXingUtil.decode("FrcFs22AFsckF2tsDtFqEtF1posFdFgiFseFtmelpsEfhkF2anmelpFlF1ikrotcnEqEq2FfqmcDsrFor22FgFrcgDscFs22FgEeFtE2sfFs22sCoEsaF2tsD1FpeE2eFsssEciFsFnmelpFcFhkF2tcnEqEpFgkrotcnEqrEtFermcDsrE222FgBmcmr22DaEfnaF222sD1FpeForeF2tssEfiFpEoeFssD1iFstEqFppDgFstcnEqEpFg11FscnEqrAoAF2ClAEsDmDtCtBaDlAFbAEpAAAAAD2FgBiBqoBbnBaBoAAAAAAAEgDqAdBqAFrBaBoACdAAf1AACgAAAeBbCamDgEifAE2AABa1C1BgFdiAAACoCeE1ADiEifDaAEqAAFe1AcFbcAAAAAF1iFaAAACpACmFmAAAAAAAACrDaAAADG0");
  ShouXingUtil.SHUO_KB = [1457698231017e-6, 29.53067166, 1546082512234e-6, 29.53085106, 16406407353e-4, 29.5306, 1642472151543e-6, 29.53085439, 16834305093e-4, 29.53086148, 1752148041079e-6, 29.53085097, 1807665420323e-6, 29.53059851, 18836181141e-4, 29.5306, 19073607047e-4, 29.5306, 19365962249e-4, 29.5306, 19391356753e-4, 29.5306, 1947168];
  ShouXingUtil.SB = _ShouXingUtil.decode("EqoFscDcrFpmEsF2DfFideFelFpFfFfFiaipqti1ksttikptikqckstekqttgkqttgkqteksttikptikq2fjstgjqttjkqttgkqtekstfkptikq2tijstgjiFkirFsAeACoFsiDaDiADc1AFbBfgdfikijFifegF1FhaikgFag1E2btaieeibggiffdeigFfqDfaiBkF1kEaikhkigeidhhdiegcFfakF1ggkidbiaedksaFffckekidhhdhdikcikiakicjF1deedFhFccgicdekgiFbiaikcfi1kbFibefgEgFdcFkFeFkdcfkF1kfkcickEiFkDacFiEfbiaejcFfffkhkdgkaiei1ehigikhdFikfckF1dhhdikcfgjikhfjicjicgiehdikcikggcifgiejF1jkieFhegikggcikFegiegkfjebhigikggcikdgkaFkijcfkcikfkcifikiggkaeeigefkcdfcfkhkdgkegieidhijcFfakhfgeidieidiegikhfkfckfcjbdehdikggikgkfkicjicjF1dbidikFiggcifgiejkiegkigcdiegfggcikdbgfgefjF1kfegikggcikdgFkeeijcfkcikfkekcikdgkabhkFikaffcfkhkdgkegbiaekfkiakicjhfgqdq2fkiakgkfkhfkfcjiekgFebicggbedF1jikejbbbiakgbgkacgiejkijjgigfiakggfggcibFifjefjF1kfekdgjcibFeFkijcfkfhkfkeaieigekgbhkfikidfcjeaibgekgdkiffiffkiakF1jhbakgdki1dj1ikfkicjicjieeFkgdkicggkighdF1jfgkgfgbdkicggfggkidFkiekgijkeigfiskiggfaidheigF1jekijcikickiggkidhhdbgcfkFikikhkigeidieFikggikhkffaffijhidhhakgdkhkijF1kiakF1kfheakgdkifiggkigicjiejkieedikgdfcggkigieeiejfgkgkigbgikicggkiaideeijkefjeijikhkiggkiaidheigcikaikffikijgkiahi1hhdikgjfifaakekighie1hiaikggikhkffakicjhiahaikggikhkijF1kfejfeFhidikggiffiggkigicjiekgieeigikggiffiggkidheigkgfjkeigiegikifiggkidhedeijcfkFikikhkiggkidhh1ehigcikaffkhkiggkidhh1hhigikekfiFkFikcidhh1hitcikggikhkfkicjicghiediaikggikhkijbjfejfeFhaikggifikiggkigiejkikgkgieeigikggiffiggkigieeigekijcijikggifikiggkideedeijkefkfckikhkiggkidhh1ehijcikaffkhkiggkidhh1hhigikhkikFikfckcidhh1hiaikgjikhfjicjicgiehdikcikggifikigiejfejkieFhegikggifikiggfghigkfjeijkhigikggifikiggkigieeijcijcikfksikifikiggkidehdeijcfdckikhkiggkhghh1ehijikifffffkhsFngErD1pAfBoDd1BlEtFqA2AqoEpDqElAEsEeB2BmADlDkqBtC1FnEpDqnEmFsFsAFnllBbFmDsDiCtDmAB2BmtCgpEplCpAEiBiEoFqFtEqsDcCnFtADnFlEgdkEgmEtEsCtDmADqFtAFrAtEcCqAE1BoFqC1F1DrFtBmFtAC2ACnFaoCgADcADcCcFfoFtDlAFgmFqBq2bpEoAEmkqnEeCtAE1bAEqgDfFfCrgEcBrACfAAABqAAB1AAClEnFeCtCgAADqDoBmtAAACbFiAAADsEtBqAB2FsDqpFqEmFsCeDtFlCeDtoEpClEqAAFrAFoCgFmFsFqEnAEcCqFeCtFtEnAEeFtAAEkFnErAABbFkADnAAeCtFeAfBoAEpFtAABtFqAApDcCGJ");
  var _LunarYear = class {
    static fromYear(lunarYear) {
      let y;
      if (!_LunarYear._CACHE_YEAR || _LunarYear._CACHE_YEAR.getYear() != lunarYear) {
        y = new _LunarYear(lunarYear);
        _LunarYear._CACHE_YEAR = y;
      } else {
        y = _LunarYear._CACHE_YEAR;
      }
      return y;
    }
    constructor(lunarYear) {
      this._year = lunarYear;
      this._months = [];
      this._jieQiJulianDays = [];
      const offset = lunarYear - 4;
      let yearGanIndex = offset % 10;
      let yearZhiIndex = offset % 12;
      if (yearGanIndex < 0) {
        yearGanIndex += 10;
      }
      if (yearZhiIndex < 0) {
        yearZhiIndex += 12;
      }
      this._ganIndex = yearGanIndex;
      this._zhiIndex = yearZhiIndex;
      this.compute();
    }
    compute() {
      const jq = [];
      const hs = [];
      const dayCounts = [];
      const months = [];
      let i, j;
      const currentYear = this._year;
      let jd = Math.floor((currentYear - 2e3) * 365.2422 + 180);
      let w = Math.floor((jd - 355 + 183) / 365.2422) * 365.2422 + 355;
      if (ShouXingUtil.calcQi(w) > jd) {
        w -= 365.2422;
      }
      for (i = 0; i < 26; i++) {
        jq.push(ShouXingUtil.calcQi(w + 15.2184 * i));
      }
      for (i = 0, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i++) {
        if (i === 0) {
          jd = ShouXingUtil.qiAccurate2(jq[0] - 15.2184);
        } else if (i <= 26) {
          jd = ShouXingUtil.qiAccurate2(jq[i - 1]);
        } else {
          jd = ShouXingUtil.qiAccurate2(jq[25] + 15.2184 * (i - 26));
        }
        this._jieQiJulianDays.push(jd + Solar.J2000);
      }
      w = ShouXingUtil.calcShuo(jq[0]);
      if (w > jq[0]) {
        w -= 29.53;
      }
      for (i = 0; i < 16; i++) {
        hs.push(ShouXingUtil.calcShuo(w + 29.5306 * i));
      }
      for (i = 0; i < 15; i++) {
        dayCounts.push(Math.floor(hs[i + 1] - hs[i]));
        months.push(i);
      }
      const prevYear = currentYear - 1;
      let leapIndex = 16;
      if (_LunarYear._LEAP_11.indexOf(currentYear) > -1) {
        leapIndex = 13;
      } else if (_LunarYear._LEAP_12.indexOf(currentYear) > -1) {
        leapIndex = 14;
      } else if (hs[13] <= jq[24]) {
        i = 1;
        while (hs[i + 1] > jq[2 * i] && i < 13) {
          i++;
        }
        leapIndex = i;
      }
      for (j = leapIndex; j < 15; j++) {
        months[j] -= 1;
      }
      const ymc = [11, 12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
      let fm = -1;
      let index = -1;
      let y = prevYear;
      for (i = 0; i < 15; i++) {
        const dm = hs[i] + Solar.J2000;
        const v2 = months[i];
        let mc = ymc[v2 % 12];
        if (1724360 <= dm && dm < 1729794) {
          mc = ymc[(v2 + 1) % 12];
        } else if (1807724 <= dm && dm < 1808699) {
          mc = ymc[(v2 + 1) % 12];
        } else if (dm == 1729794 || dm == 1808699) {
          mc = 12;
        }
        if (fm == -1) {
          fm = mc;
          index = mc;
        }
        if (mc < fm) {
          y += 1;
          index = 1;
        }
        fm = mc;
        if (i == leapIndex) {
          mc = -mc;
        } else if (dm == 1729794 || dm == 1808699) {
          mc = -11;
        }
        this._months.push(new LunarMonth(y, mc, dayCounts[i], hs[i] + Solar.J2000, index));
        index++;
      }
    }
    getYear() {
      return this._year;
    }
    getGanIndex() {
      return this._ganIndex;
    }
    getZhiIndex() {
      return this._zhiIndex;
    }
    getGan() {
      return LunarUtil.GAN[this._ganIndex + 1];
    }
    getZhi() {
      return LunarUtil.ZHI[this._zhiIndex + 1];
    }
    getGanZhi() {
      return this.getGan() + this.getZhi();
    }
    getJieQiJulianDays() {
      return this._jieQiJulianDays;
    }
    getDayCount() {
      let n = 0;
      for (let i = 0, j = this._months.length; i < j; i++) {
        const m = this._months[i];
        if (m.getYear() == this._year) {
          n += m.getDayCount();
        }
      }
      return n;
    }
    getMonths() {
      return this._months;
    }
    getMonthsInYear() {
      const l = [];
      for (let i = 0, j = this._months.length; i < j; i++) {
        const m = this._months[i];
        if (m.getYear() == this._year) {
          l.push(m);
        }
      }
      return l;
    }
    getMonth(lunarMonth) {
      for (let i = 0, j = this._months.length; i < j; i++) {
        const m = this._months[i];
        if (m.getYear() == this._year && m.getMonth() == lunarMonth) {
          return m;
        }
      }
      return null;
    }
    getLeapMonth() {
      for (let i = 0, j = this._months.length; i < j; i++) {
        const m = this._months[i];
        if (m.getYear() == this._year && m.isLeap()) {
          return Math.abs(m.getMonth());
        }
      }
      return 0;
    }
    toString() {
      return `${this.getYear()}`;
    }
    toFullString() {
      return `${this.getYear()}\u5E74`;
    }
    _getZaoByGan(index, name) {
      const month = this.getMonth(1);
      if (null == month) {
        return "";
      }
      let offset = index - Solar.fromJulianDay(month.getFirstJulianDay()).getLunar().getDayGanIndex();
      if (offset < 0) {
        offset += 10;
      }
      return name.replace("\u51E0", LunarUtil.NUMBER[offset + 1]);
    }
    _getZaoByZhi(index, name) {
      const month = this.getMonth(1);
      if (null == month) {
        return "";
      }
      let offset = index - Solar.fromJulianDay(month.getFirstJulianDay()).getLunar().getDayZhiIndex();
      if (offset < 0) {
        offset += 12;
      }
      return name.replace("\u51E0", LunarUtil.NUMBER[offset + 1]);
    }
    getTouLiang() {
      return this._getZaoByZhi(0, "\u51E0\u9F20\u5077\u7CAE");
    }
    getCaoZi() {
      return this._getZaoByZhi(0, "\u8349\u5B50\u51E0\u5206");
    }
    getGengTian() {
      return this._getZaoByZhi(1, "\u51E0\u725B\u8015\u7530");
    }
    getHuaShou() {
      return this._getZaoByZhi(3, "\u82B1\u6536\u51E0\u5206");
    }
    getZhiShui() {
      return this._getZaoByZhi(4, "\u51E0\u9F99\u6CBB\u6C34");
    }
    getTuoGu() {
      return this._getZaoByZhi(6, "\u51E0\u9A6C\u9A6E\u8C37");
    }
    getQiangMi() {
      return this._getZaoByZhi(9, "\u51E0\u9E21\u62A2\u7C73");
    }
    getKanCan() {
      return this._getZaoByZhi(9, "\u51E0\u59D1\u770B\u8695");
    }
    getGongZhu() {
      return this._getZaoByZhi(11, "\u51E0\u5C60\u5171\u732A");
    }
    getJiaTian() {
      return this._getZaoByGan(0, "\u7532\u7530\u51E0\u5206");
    }
    getFenBing() {
      return this._getZaoByGan(2, "\u51E0\u4EBA\u5206\u997C");
    }
    getDeJin() {
      return this._getZaoByGan(7, "\u51E0\u65E5\u5F97\u91D1");
    }
    getRenBing() {
      return this._getZaoByGan(2, this._getZaoByZhi(2, "\u51E0\u4EBA\u51E0\u4E19"));
    }
    getRenChu() {
      return this._getZaoByGan(3, this._getZaoByZhi(2, "\u51E0\u4EBA\u51E0\u9504"));
    }
    getYuan() {
      return _LunarYear.YUAN[Math.floor((this._year + 2696) / 60) % 3] + "\u5143";
    }
    getYun() {
      return _LunarYear.YUN[Math.floor((this._year + 2696) / 20) % 9] + "\u8FD0";
    }
    getNineStar() {
      const index = LunarUtil.getJiaZiIndex(this.getGanZhi()) + 1;
      const yuan = Math.floor(this._year + 2696) / 60 % 3;
      let offset = (62 + yuan * 3 - index) % 9;
      if (0 == offset) {
        offset = 9;
      }
      return NineStar.fromIndex(offset - 1);
    }
    getPositionXi() {
      return LunarUtil.POSITION_XI[this._ganIndex + 1];
    }
    getPositionXiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionXi()];
    }
    getPositionYangGui() {
      return LunarUtil.POSITION_YANG_GUI[this._ganIndex + 1];
    }
    getPositionYangGuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionYangGui()];
    }
    getPositionYinGui() {
      return LunarUtil.POSITION_YIN_GUI[this._ganIndex + 1];
    }
    getPositionYinGuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionYinGui()];
    }
    getPositionFu(sect = 2) {
      return (1 == sect ? LunarUtil.POSITION_FU : LunarUtil.POSITION_FU_2)[this._ganIndex + 1];
    }
    getPositionFuDesc(sect = 2) {
      return LunarUtil.POSITION_DESC[this.getPositionFu(sect)];
    }
    getPositionCai() {
      return LunarUtil.POSITION_CAI[this._ganIndex + 1];
    }
    getPositionCaiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionCai()];
    }
    getPositionTaiSui() {
      return LunarUtil.POSITION_TAI_SUI_YEAR[this._zhiIndex];
    }
    getPositionTaiSuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionTaiSui()];
    }
    next(n) {
      return _LunarYear.fromYear(this._year + n);
    }
  };
  var LunarYear = _LunarYear;
  LunarYear.YUAN = ["\u4E0B", "\u4E0A", "\u4E2D"];
  LunarYear.YUN = ["\u4E03", "\u516B", "\u4E5D", "\u4E00", "\u4E8C", "\u4E09", "\u56DB", "\u4E94", "\u516D"];
  LunarYear._LEAP_11 = [75, 94, 170, 265, 322, 398, 469, 553, 583, 610, 678, 735, 754, 773, 849, 887, 936, 1050, 1069, 1126, 1145, 1164, 1183, 1259, 1278, 1308, 1373, 1403, 1441, 1460, 1498, 1555, 1593, 1612, 1631, 1642, 2033, 2128, 2147, 2242, 2614, 2728, 2910, 3062, 3244, 3339, 3616, 3711, 3730, 3825, 4007, 4159, 4197, 4322, 4341, 4379, 4417, 4531, 4599, 4694, 4713, 4789, 4808, 4971, 5085, 5104, 5161, 5180, 5199, 5294, 5305, 5476, 5677, 5696, 5772, 5791, 5848, 5886, 6049, 6068, 6144, 6163, 6258, 6402, 6440, 6497, 6516, 6630, 6641, 6660, 6679, 6736, 6774, 6850, 6869, 6899, 6918, 6994, 7013, 7032, 7051, 7070, 7089, 7108, 7127, 7146, 7222, 7271, 7290, 7309, 7366, 7385, 7404, 7442, 7461, 7480, 7491, 7499, 7594, 7624, 7643, 7662, 7681, 7719, 7738, 7814, 7863, 7882, 7901, 7939, 7958, 7977, 7996, 8034, 8053, 8072, 8091, 8121, 8159, 8186, 8216, 8235, 8254, 8273, 8311, 8330, 8341, 8349, 8368, 8444, 8463, 8474, 8493, 8531, 8569, 8588, 8626, 8664, 8683, 8694, 8702, 8713, 8721, 8751, 8789, 8808, 8816, 8827, 8846, 8884, 8903, 8922, 8941, 8971, 9036, 9066, 9085, 9104, 9123, 9142, 9161, 9180, 9199, 9218, 9256, 9294, 9313, 9324, 9343, 9362, 9381, 9419, 9438, 9476, 9514, 9533, 9544, 9552, 9563, 9571, 9582, 9601, 9639, 9658, 9666, 9677, 9696, 9734, 9753, 9772, 9791, 9802, 9821, 9886, 9897, 9916, 9935, 9954, 9973, 9992];
  LunarYear._LEAP_12 = [37, 56, 113, 132, 151, 189, 208, 227, 246, 284, 303, 341, 360, 379, 417, 436, 458, 477, 496, 515, 534, 572, 591, 629, 648, 667, 697, 716, 792, 811, 830, 868, 906, 925, 944, 963, 982, 1001, 1020, 1039, 1058, 1088, 1153, 1202, 1221, 1240, 1297, 1335, 1392, 1411, 1422, 1430, 1517, 1525, 1536, 1574, 3358, 3472, 3806, 3988, 4751, 4941, 5066, 5123, 5275, 5343, 5438, 5457, 5495, 5533, 5552, 5715, 5810, 5829, 5905, 5924, 6421, 6535, 6793, 6812, 6888, 6907, 7002, 7184, 7260, 7279, 7374, 7556, 7746, 7757, 7776, 7833, 7852, 7871, 7966, 8015, 8110, 8129, 8148, 8224, 8243, 8338, 8406, 8425, 8482, 8501, 8520, 8558, 8596, 8607, 8615, 8645, 8740, 8778, 8835, 8865, 8930, 8960, 8979, 8998, 9017, 9055, 9074, 9093, 9112, 9150, 9188, 9237, 9275, 9332, 9351, 9370, 9408, 9427, 9446, 9457, 9465, 9495, 9560, 9590, 9628, 9647, 9685, 9715, 9742, 9780, 9810, 9818, 9829, 9848, 9867, 9905, 9924, 9943, 9962, 1e4];
  LunarYear._CACHE_YEAR = null;
  var LunarTime = class _LunarTime {
    static fromYmdHms(lunarYear, lunarMonth, lunarDay, hour, minute, second) {
      return new _LunarTime(lunarYear, lunarMonth, lunarDay, hour, minute, second);
    }
    constructor(lunarYear, lunarMonth, lunarDay, hour, minute, second) {
      this._lunar = Lunar.fromYmdHms(lunarYear, lunarMonth, lunarDay, hour, minute, second);
      this._zhiIndex = LunarUtil.getTimeZhiIndex([(hour < 10 ? "0" : "") + hour, (minute < 10 ? "0" : "") + minute].join(":"));
      this._ganIndex = (this._lunar.getDayGanIndexExact() % 5 * 2 + this._zhiIndex) % 10;
    }
    getGanIndex() {
      return this._ganIndex;
    }
    getZhiIndex() {
      return this._zhiIndex;
    }
    getGan() {
      return LunarUtil.GAN[this._ganIndex + 1];
    }
    getZhi() {
      return LunarUtil.ZHI[this._zhiIndex + 1];
    }
    getGanZhi() {
      return this.getGan() + this.getZhi();
    }
    getShengXiao() {
      return LunarUtil.SHENGXIAO[this._zhiIndex + 1];
    }
    getPositionXi() {
      return LunarUtil.POSITION_XI[this._ganIndex + 1];
    }
    getPositionXiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionXi()];
    }
    getPositionYangGui() {
      return LunarUtil.POSITION_YANG_GUI[this._ganIndex + 1];
    }
    getPositionYangGuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionYangGui()];
    }
    getPositionYinGui() {
      return LunarUtil.POSITION_YIN_GUI[this._ganIndex + 1];
    }
    getPositionYinGuiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionYinGui()];
    }
    getPositionFu(sect = 2) {
      return (1 === sect ? LunarUtil.POSITION_FU : LunarUtil.POSITION_FU_2)[this._ganIndex + 1];
    }
    getPositionFuDesc(sect = 2) {
      return LunarUtil.POSITION_DESC[this.getPositionFu(sect)];
    }
    getPositionCai() {
      return LunarUtil.POSITION_CAI[this._ganIndex + 1];
    }
    getPositionCaiDesc() {
      return LunarUtil.POSITION_DESC[this.getPositionCai()];
    }
    getNaYin() {
      return LunarUtil.NAYIN[this.getGanZhi()];
    }
    getTianShen() {
      return LunarUtil.TIAN_SHEN[(this._zhiIndex + LunarUtil.ZHI_TIAN_SHEN_OFFSET[this._lunar.getDayZhiExact()]) % 12 + 1];
    }
    getTianShenType() {
      return LunarUtil.TIAN_SHEN_TYPE[this.getTianShen()];
    }
    getTianShenLuck() {
      return LunarUtil.TIAN_SHEN_TYPE_LUCK[this.getTianShenType()];
    }
    getChong() {
      return LunarUtil.CHONG[this._zhiIndex];
    }
    getSha() {
      return LunarUtil.SHA[this.getZhi()];
    }
    getChongShengXiao() {
      const chong = this.getChong();
      for (let i = 0, j = LunarUtil.ZHI.length; i < j; i++) {
        if (LunarUtil.ZHI[i] === chong) {
          return LunarUtil.SHENGXIAO[i];
        }
      }
      return "";
    }
    getChongDesc() {
      return "(" + this.getChongGan() + this.getChong() + ")" + this.getChongShengXiao();
    }
    getChongGan() {
      return LunarUtil.CHONG_GAN[this._ganIndex];
    }
    getChongGanTie() {
      return LunarUtil.CHONG_GAN_TIE[this._ganIndex];
    }
    getYi() {
      return LunarUtil.getTimeYi(this._lunar.getDayInGanZhiExact(), this.getGanZhi());
    }
    getJi() {
      return LunarUtil.getTimeJi(this._lunar.getDayInGanZhiExact(), this.getGanZhi());
    }
    getNineStar() {
      const solarYmd = this._lunar.getSolar().toYmd();
      const jieQi = this._lunar.getJieQiTable();
      let asc = false;
      if (solarYmd >= jieQi[I18n.getMessage("jq.dongZhi")].toYmd() && solarYmd < jieQi[I18n.getMessage("jq.xiaZhi")].toYmd()) {
        asc = true;
      }
      const offset = asc ? [0, 3, 6] : [8, 5, 2];
      const start = offset[this._lunar.getDayZhiIndex() % 3];
      const index = asc ? start + this._zhiIndex : start + 9 - this._zhiIndex;
      return NineStar.fromIndex(index % 9);
    }
    getXun() {
      return LunarUtil.getXun(this.getGanZhi());
    }
    getXunKong() {
      return LunarUtil.getXunKong(this.getGanZhi());
    }
    getMinHm() {
      let hour = this._lunar.getHour();
      if (hour < 1) {
        return "00:00";
      } else if (hour > 22) {
        return "23:00";
      }
      if (hour % 2 === 0) {
        hour -= 1;
      }
      return (hour < 10 ? "0" : "") + hour + ":00";
    }
    getMaxHm() {
      let hour = this._lunar.getHour();
      if (hour < 1) {
        return "00:59";
      } else if (hour > 22) {
        return "23:59";
      }
      if (hour % 2 !== 0) {
        hour += 1;
      }
      return (hour < 10 ? "0" : "") + hour + ":59";
    }
    toString() {
      return this.getGanZhi();
    }
  };
  var _Foto = class {
    constructor(lunar) {
      this._lunar = lunar;
    }
    static fromLunar(lunar) {
      return new _Foto(lunar);
    }
    static fromYmdHms(lunarYear, lunarMonth, lunarDay, hour, minute, second) {
      return _Foto.fromLunar(Lunar.fromYmdHms(lunarYear + _Foto.DEAD_YEAR - 1, lunarMonth, lunarDay, hour, minute, second));
    }
    static fromYmd(lunarYear, lunarMonth, lunarDay) {
      return _Foto.fromYmdHms(lunarYear, lunarMonth, lunarDay, 0, 0, 0);
    }
    getLunar() {
      return this._lunar;
    }
    getYear() {
      const sy = this._lunar.getSolar().getYear();
      let y = sy - _Foto.DEAD_YEAR;
      if (sy === this._lunar.getYear()) {
        y++;
      }
      return y;
    }
    getMonth() {
      return this._lunar.getMonth();
    }
    getDay() {
      return this._lunar.getDay();
    }
    getYearInChinese() {
      const y = this.getYear() + "";
      let s = "";
      const zero = "0".charCodeAt(0);
      for (let i = 0, j = y.length; i < j; i++) {
        s += LunarUtil.NUMBER[y.charCodeAt(i) - zero];
      }
      return s;
    }
    getMonthInChinese() {
      return this._lunar.getMonthInChinese();
    }
    getDayInChinese() {
      return this._lunar.getDayInChinese();
    }
    getFestivals() {
      const l = FotoUtil.FESTIVAL[this.getMonth() + "-" + this.getDay()];
      return l ? l : [];
    }
    getOtherFestivals() {
      const l = [];
      const fs = FotoUtil.OTHER_FESTIVAL[this.getMonth() + "-" + this.getDay()];
      if (fs) {
        fs.forEach((f) => {
          l.push(f);
        });
      }
      return l;
    }
    isMonthZhai() {
      const m = this.getMonth();
      return 1 === m || 5 === m || 9 === m;
    }
    isDayYangGong() {
      const l = this.getFestivals();
      for (let i = 0, j = l.length; i < j; i++) {
        if ("\u6768\u516C\u5FCC" === l[i].getName()) {
          return true;
        }
      }
      return false;
    }
    isDayZhaiShuoWang() {
      const d = this.getDay();
      return 1 === d || 15 === d;
    }
    isDayZhaiSix() {
      const d = this.getDay();
      if (8 === d || 14 === d || 15 === d || 23 === d || 29 === d || 30 === d) {
        return true;
      } else if (28 === d) {
        const m = LunarMonth.fromYm(this._lunar.getYear(), this.getMonth());
        if (null != m && 30 !== m.getDayCount()) {
          return true;
        }
      }
      return false;
    }
    isDayZhaiTen() {
      const d = this.getDay();
      return 1 === d || 8 === d || 14 === d || 15 === d || 18 === d || 23 === d || 24 === d || 28 === d || 29 === d || 30 === d;
    }
    isDayZhaiGuanYin() {
      const k = this.getMonth() + "-" + this.getDay();
      for (let i = 0, j = FotoUtil.DAY_ZHAI_GUAN_YIN.length; i < j; i++) {
        if (k === FotoUtil.DAY_ZHAI_GUAN_YIN[i]) {
          return true;
        }
      }
      return false;
    }
    getXiu() {
      return FotoUtil.getXiu(this.getMonth(), this.getDay());
    }
    getXiuLuck() {
      return LunarUtil.XIU_LUCK[this.getXiu()];
    }
    getXiuSong() {
      return LunarUtil.XIU_SONG[this.getXiu()];
    }
    getZheng() {
      return LunarUtil.ZHENG[this.getXiu()];
    }
    getAnimal() {
      return LunarUtil.ANIMAL[this.getXiu()];
    }
    getGong() {
      return LunarUtil.GONG[this.getXiu()];
    }
    getShou() {
      return LunarUtil.SHOU[this.getGong()];
    }
    toString() {
      return this.getYearInChinese() + "\u5E74" + this.getMonthInChinese() + "\u6708" + this.getDayInChinese();
    }
    toFullString() {
      let s = this.toString();
      const festivals = this.getFestivals();
      for (let i = 0, j = festivals.length; i < j; i++) {
        s += " (" + festivals[i] + ")";
      }
      return s;
    }
  };
  var Foto = _Foto;
  Foto.DEAD_YEAR = -543;
  var _Tao = class {
    constructor(lunar) {
      this._lunar = lunar;
    }
    static fromLunar(lunar) {
      return new _Tao(lunar);
    }
    static fromYmdHms(lunarYear, lunarMonth, lunarDay, hour, minute, second) {
      return _Tao.fromLunar(Lunar.fromYmdHms(lunarYear + _Tao.BIRTH_YEAR, lunarMonth, lunarDay, hour, minute, second));
    }
    static fromYmd(lunarYear, lunarMonth, lunarDay) {
      return _Tao.fromYmdHms(lunarYear, lunarMonth, lunarDay, 0, 0, 0);
    }
    getLunar() {
      return this._lunar;
    }
    getYear() {
      return this._lunar.getYear() - _Tao.BIRTH_YEAR;
    }
    getMonth() {
      return this._lunar.getMonth();
    }
    getDay() {
      return this._lunar.getDay();
    }
    getYearInChinese() {
      const y = this.getYear() + "";
      let s = "";
      const zero = "0".charCodeAt(0);
      for (let i = 0, j = y.length; i < j; i++) {
        s += LunarUtil.NUMBER[y.charCodeAt(i) - zero];
      }
      return s;
    }
    getMonthInChinese() {
      return this._lunar.getMonthInChinese();
    }
    getDayInChinese() {
      return this._lunar.getDayInChinese();
    }
    getFestivals() {
      const l = [];
      const fs = TaoUtil.FESTIVAL[this.getMonth() + "-" + this.getDay()];
      if (fs) {
        fs.forEach((f2) => {
          l.push(f2);
        });
      }
      const jq = this._lunar.getJieQi();
      if (I18n.getMessage("jq.dongZhi") === jq) {
        l.push(new TaoFestival("\u5143\u59CB\u5929\u5C0A\u5723\u8BDE"));
      } else if (I18n.getMessage("jq.xiaZhi") === jq) {
        l.push(new TaoFestival("\u7075\u5B9D\u5929\u5C0A\u5723\u8BDE"));
      }
      let f = TaoUtil.BA_JIE[jq];
      if (f) {
        l.push(new TaoFestival(f));
      }
      f = TaoUtil.BA_HUI[this._lunar.getDayInGanZhi()];
      if (f) {
        l.push(new TaoFestival(f));
      }
      return l;
    }
    _isDayIn(days) {
      const md = this.getMonth() + "-" + this.getDay();
      for (let i = 0, j = days.length; i < j; i++) {
        if (md === days[i]) {
          return true;
        }
      }
      return false;
    }
    isDaySanHui() {
      return this._isDayIn(TaoUtil.SAN_HUI);
    }
    isDaySanYuan() {
      return this._isDayIn(TaoUtil.SAN_YUAN);
    }
    isDayBaJie() {
      return !!TaoUtil.BA_JIE[this._lunar.getJieQi()];
    }
    isDayWuLa() {
      return this._isDayIn(TaoUtil.WU_LA);
    }
    isDayBaHui() {
      return !!TaoUtil.BA_HUI[this._lunar.getDayInGanZhi()];
    }
    isDayMingWu() {
      return I18n.getMessage("tg.wu") === this._lunar.getDayGan();
    }
    isDayAnWu() {
      return this._lunar.getDayZhi() === TaoUtil.AN_WU[Math.abs(this.getMonth()) - 1];
    }
    isDayWu() {
      return this.isDayMingWu() || this.isDayAnWu();
    }
    isDayTianShe() {
      let ret = false;
      const mz = this._lunar.getMonthZhi();
      const dgz = this._lunar.getDayInGanZhi();
      if ([I18n.getMessage("dz.yin"), I18n.getMessage("dz.mao"), I18n.getMessage("dz.chen")].join(",").indexOf(mz) > -1) {
        if (I18n.getMessage("jz.wuYin") === dgz) {
          ret = true;
        }
      } else if ([I18n.getMessage("dz.si"), I18n.getMessage("dz.wu"), I18n.getMessage("dz.wei")].join(",").indexOf(mz) > -1) {
        if (I18n.getMessage("jz.jiaWu") === dgz) {
          ret = true;
        }
      } else if ([I18n.getMessage("dz.shen"), I18n.getMessage("dz.you"), I18n.getMessage("dz.xu")].join(",").indexOf(mz) > -1) {
        if (I18n.getMessage("jz.wuShen") === dgz) {
          ret = true;
        }
      } else if ([I18n.getMessage("dz.hai"), I18n.getMessage("dz.zi"), I18n.getMessage("dz.chou")].join(",").indexOf(mz) > -1) {
        if (I18n.getMessage("jz.jiaZi") === dgz) {
          ret = true;
        }
      }
      return ret;
    }
    toString() {
      return this.getYearInChinese() + "\u5E74" + this.getMonthInChinese() + "\u6708" + this.getDayInChinese();
    }
    toFullString() {
      return "\u9053\u6B77" + this.getYearInChinese() + "\u5E74\uFF0C\u5929\u904B" + this._lunar.getYearInGanZhi() + "\u5E74\uFF0C" + this._lunar.getMonthInGanZhi() + "\u6708\uFF0C" + this._lunar.getDayInGanZhi() + "\u65E5\u3002" + this.getMonthInChinese() + "\u6708" + this.getDayInChinese() + "\u65E5\uFF0C" + this._lunar.getTimeZhi() + "\u6642\u3002";
    }
  };
  var Tao = _Tao;
  Tao.BIRTH_YEAR = -2697;
  var Lunar = class _Lunar {
    static fromYmd(lunarYear, lunarMonth, lunarDay) {
      return _Lunar.fromYmdHms(lunarYear, lunarMonth, lunarDay, 0, 0, 0);
    }
    static fromYmdHms(lunarYear, lunarMonth, lunarDay, hour, minute, second) {
      let y = LunarYear.fromYear(lunarYear);
      const m = y.getMonth(lunarMonth);
      if (null == m) {
        throw new Error(`wrong lunar year ${lunarYear} month ${lunarMonth}`);
      }
      if (lunarDay < 1) {
        throw new Error("lunar day must bigger than 0");
      }
      const days = m.getDayCount();
      if (lunarDay > days) {
        throw new Error(`only ${days} days in lunar year ${lunarYear} month ${lunarMonth}`);
      }
      const noon = Solar.fromJulianDay(m.getFirstJulianDay() + lunarDay - 1);
      const solar = Solar.fromYmdHms(noon.getYear(), noon.getMonth(), noon.getDay(), hour, minute, second);
      if (noon.getYear() !== lunarYear) {
        y = LunarYear.fromYear(noon.getYear());
      }
      return new _Lunar(lunarYear, lunarMonth, lunarDay, hour, minute, second, solar, y);
    }
    static fromSolar(solar) {
      let lunarYear = 0;
      let lunarMonth = 0;
      let lunarDay = 0;
      const ly = LunarYear.fromYear(solar.getYear());
      const lms = ly.getMonths();
      for (let i = 0, j = lms.length; i < j; i++) {
        const m = lms[i];
        const days = solar.subtract(Solar.fromJulianDay(m.getFirstJulianDay()));
        if (days < m.getDayCount()) {
          lunarYear = m.getYear();
          lunarMonth = m.getMonth();
          lunarDay = days + 1;
          break;
        }
      }
      return new _Lunar(lunarYear, lunarMonth, lunarDay, solar.getHour(), solar.getMinute(), solar.getSecond(), solar, ly);
    }
    static fromDate(date) {
      return _Lunar.fromSolar(Solar.fromDate(date));
    }
    static _computeJieQi(o, ly) {
      const julianDays = ly.getJieQiJulianDays();
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i++) {
        const key = LunarUtil.JIE_QI_IN_USE[i];
        o.jieQiList.push(key);
        o.jieQi[key] = Solar.fromJulianDay(julianDays[i]);
      }
    }
    static _computeYear(o, solar, year) {
      const offset = year - 4;
      let yearGanIndex = offset % 10;
      let yearZhiIndex = offset % 12;
      if (yearGanIndex < 0) {
        yearGanIndex += 10;
      }
      if (yearZhiIndex < 0) {
        yearZhiIndex += 12;
      }
      let g = yearGanIndex;
      let z = yearZhiIndex;
      let gExact = yearGanIndex;
      let zExact = yearZhiIndex;
      const solarYear = solar.getYear();
      const solarYmd = solar.toYmd();
      const solarYmdHms = solar.toYmdHms();
      let liChun = o.jieQi[I18n.getMessage("jq.liChun")];
      if (liChun.getYear() != solarYear) {
        liChun = o.jieQi["LI_CHUN"];
      }
      const liChunYmd = liChun.toYmd();
      const liChunYmdHms = liChun.toYmdHms();
      if (year === solarYear) {
        if (solarYmd < liChunYmd) {
          g--;
          z--;
        }
        if (solarYmdHms < liChunYmdHms) {
          gExact--;
          zExact--;
        }
      } else if (year < solarYear) {
        if (solarYmd >= liChunYmd) {
          g++;
          z++;
        }
        if (solarYmdHms >= liChunYmdHms) {
          gExact++;
          zExact++;
        }
      }
      o.yearGanIndex = yearGanIndex;
      o.yearZhiIndex = yearZhiIndex;
      o.yearGanIndexByLiChun = (g < 0 ? g + 10 : g) % 10;
      o.yearZhiIndexByLiChun = (z < 0 ? z + 12 : z) % 12;
      o.yearGanIndexExact = (gExact < 0 ? gExact + 10 : gExact) % 10;
      o.yearZhiIndexExact = (zExact < 0 ? zExact + 12 : zExact) % 12;
    }
    static _computeMonth(o, solar) {
      let start = null;
      let end = null;
      const ymd = solar.toYmd();
      const time = solar.toYmdHms();
      const size = LunarUtil.JIE_QI_IN_USE.length;
      let index = -3;
      for (let i = 0; i < size; i += 2) {
        end = o.jieQi[LunarUtil.JIE_QI_IN_USE[i]];
        const symd = null == start ? ymd : start.toYmd();
        if (ymd >= symd && ymd < end.toYmd()) {
          break;
        }
        start = end;
        index++;
      }
      let offset = ((o.yearGanIndexByLiChun + (index < 0 ? 1 : 0)) % 5 + 1) * 2 % 10;
      o.monthGanIndex = ((index < 0 ? index + 10 : index) + offset) % 10;
      o.monthZhiIndex = ((index < 0 ? index + 12 : index) + LunarUtil.BASE_MONTH_ZHI_INDEX) % 12;
      start = null;
      index = -3;
      for (let i = 0; i < size; i += 2) {
        end = o.jieQi[LunarUtil.JIE_QI_IN_USE[i]];
        const stime = null == start ? time : start.toYmdHms();
        if (time >= stime && time < end.toYmdHms()) {
          break;
        }
        start = end;
        index++;
      }
      offset = ((o.yearGanIndexExact + (index < 0 ? 1 : 0)) % 5 + 1) * 2 % 10;
      o.monthGanIndexExact = ((index < 0 ? index + 10 : index) + offset) % 10;
      o.monthZhiIndexExact = ((index < 0 ? index + 12 : index) + LunarUtil.BASE_MONTH_ZHI_INDEX) % 12;
    }
    static _computeDay(o, solar, hour, minute) {
      const noon = Solar.fromYmdHms(solar.getYear(), solar.getMonth(), solar.getDay(), 12, 0, 0);
      const offset = Math.floor(noon.getJulianDay()) - 11;
      const dayGanIndex = offset % 10;
      const dayZhiIndex = offset % 12;
      o.dayGanIndex = dayGanIndex;
      o.dayZhiIndex = dayZhiIndex;
      let dayGanExact = dayGanIndex;
      let dayZhiExact = dayZhiIndex;
      o.dayGanIndexExact2 = dayGanExact;
      o.dayZhiIndexExact2 = dayZhiExact;
      const hm = (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
      if (hm >= "23:00" && hm <= "23:59") {
        dayGanExact++;
        if (dayGanExact >= 10) {
          dayGanExact -= 10;
        }
        dayZhiExact++;
        if (dayZhiExact >= 12) {
          dayZhiExact -= 12;
        }
      }
      o.dayGanIndexExact = dayGanExact;
      o.dayZhiIndexExact = dayZhiExact;
    }
    static _computeTime(o, hour, minute) {
      const timeZhiIndex = LunarUtil.getTimeZhiIndex((hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute);
      o.timeZhiIndex = timeZhiIndex;
      o.timeGanIndex = (o.dayGanIndexExact % 5 * 2 + timeZhiIndex) % 10;
    }
    static _computeWeek(o, solar) {
      o.weekIndex = solar.getWeek();
    }
    static _compute(year, hour, minute, solar, ly) {
      const o = {
        timeGanIndex: 0,
        timeZhiIndex: 0,
        dayGanIndex: 0,
        dayZhiIndex: 0,
        dayGanIndexExact: 0,
        dayZhiIndexExact: 0,
        dayGanIndexExact2: 0,
        dayZhiIndexExact2: 0,
        monthGanIndex: 0,
        monthZhiIndex: 0,
        monthGanIndexExact: 0,
        monthZhiIndexExact: 0,
        yearGanIndex: 0,
        yearZhiIndex: 0,
        yearGanIndexByLiChun: 0,
        yearZhiIndexByLiChun: 0,
        yearGanIndexExact: 0,
        yearZhiIndexExact: 0,
        weekIndex: 0,
        jieQi: {},
        jieQiList: []
      };
      _Lunar._computeJieQi(o, ly);
      _Lunar._computeYear(o, solar, year);
      _Lunar._computeMonth(o, solar);
      _Lunar._computeDay(o, solar, hour, minute);
      _Lunar._computeTime(o, hour, minute);
      _Lunar._computeWeek(o, solar);
      return o;
    }
    constructor(year, month, day, hour, minute, second, solar, ly) {
      const info = _Lunar._compute(year, hour, minute, solar, ly);
      this._year = year;
      this._month = month;
      this._day = day;
      this._hour = hour;
      this._minute = minute;
      this._second = second;
      this._timeGanIndex = info.timeGanIndex;
      this._timeZhiIndex = info.timeZhiIndex;
      this._dayGanIndex = info.dayGanIndex;
      this._dayZhiIndex = info.dayZhiIndex;
      this._dayGanIndexExact = info.dayGanIndexExact;
      this._dayZhiIndexExact = info.dayZhiIndexExact;
      this._dayGanIndexExact2 = info.dayGanIndexExact2;
      this._dayZhiIndexExact2 = info.dayZhiIndexExact2;
      this._monthGanIndex = info.monthGanIndex;
      this._monthZhiIndex = info.monthZhiIndex;
      this._monthGanIndexExact = info.monthGanIndexExact;
      this._monthZhiIndexExact = info.monthZhiIndexExact;
      this._yearGanIndex = info.yearGanIndex;
      this._yearZhiIndex = info.yearZhiIndex;
      this._yearGanIndexByLiChun = info.yearGanIndexByLiChun;
      this._yearZhiIndexByLiChun = info.yearZhiIndexByLiChun;
      this._yearGanIndexExact = info.yearGanIndexExact;
      this._yearZhiIndexExact = info.yearZhiIndexExact;
      this._weekIndex = info.weekIndex;
      this._jieQi = info.jieQi;
      this._jieQiList = info.jieQiList;
      this._solar = solar;
      this._eightChar = new EightChar(this);
      this._lang = I18n.getLanguage();
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    getDay() {
      return this._day;
    }
    getHour() {
      return this._hour;
    }
    getMinute() {
      return this._minute;
    }
    getSecond() {
      return this._second;
    }
    getTimeGanIndex() {
      return this._timeGanIndex;
    }
    getTimeZhiIndex() {
      return this._timeZhiIndex;
    }
    getDayGanIndex() {
      return this._dayGanIndex;
    }
    getDayZhiIndex() {
      return this._dayZhiIndex;
    }
    getMonthGanIndex() {
      return this._monthGanIndex;
    }
    getMonthZhiIndex() {
      return this._monthZhiIndex;
    }
    getYearGanIndex() {
      return this._yearGanIndex;
    }
    getYearZhiIndex() {
      return this._yearZhiIndex;
    }
    getYearGanIndexByLiChun() {
      return this._yearGanIndexByLiChun;
    }
    getYearZhiIndexByLiChun() {
      return this._yearZhiIndexByLiChun;
    }
    getDayGanIndexExact() {
      return this._dayGanIndexExact;
    }
    getDayZhiIndexExact() {
      return this._dayZhiIndexExact;
    }
    getDayGanIndexExact2() {
      return this._dayGanIndexExact2;
    }
    getDayZhiIndexExact2() {
      return this._dayZhiIndexExact2;
    }
    getMonthGanIndexExact() {
      return this._monthGanIndexExact;
    }
    getMonthZhiIndexExact() {
      return this._monthZhiIndexExact;
    }
    getYearGanIndexExact() {
      return this._yearGanIndexExact;
    }
    getYearZhiIndexExact() {
      return this._yearZhiIndexExact;
    }
    getGan() {
      return this.getYearGan();
    }
    getZhi() {
      return this.getYearZhi();
    }
    getYearGan() {
      return LunarUtil.GAN[this._yearGanIndex + 1];
    }
    getYearGanByLiChun() {
      return LunarUtil.GAN[this._yearGanIndexByLiChun + 1];
    }
    getYearGanExact() {
      return LunarUtil.GAN[this._yearGanIndexExact + 1];
    }
    getYearZhi() {
      return LunarUtil.ZHI[this._yearZhiIndex + 1];
    }
    getYearZhiByLiChun() {
      return LunarUtil.ZHI[this._yearZhiIndexByLiChun + 1];
    }
    getYearZhiExact() {
      return LunarUtil.ZHI[this._yearZhiIndexExact + 1];
    }
    getYearInGanZhi() {
      return this.getYearGan() + this.getYearZhi();
    }
    getYearInGanZhiByLiChun() {
      return this.getYearGanByLiChun() + this.getYearZhiByLiChun();
    }
    getYearInGanZhiExact() {
      return this.getYearGanExact() + this.getYearZhiExact();
    }
    getMonthGan() {
      return LunarUtil.GAN[this._monthGanIndex + 1];
    }
    getMonthGanExact() {
      return LunarUtil.GAN[this._monthGanIndexExact + 1];
    }
    getMonthZhi() {
      return LunarUtil.ZHI[this._monthZhiIndex + 1];
    }
    getMonthZhiExact() {
      return LunarUtil.ZHI[this._monthZhiIndexExact + 1];
    }
    getMonthInGanZhi() {
      return this.getMonthGan() + this.getMonthZhi();
    }
    getMonthInGanZhiExact() {
      return this.getMonthGanExact() + this.getMonthZhiExact();
    }
    getDayGan() {
      return LunarUtil.GAN[this._dayGanIndex + 1];
    }
    getDayGanExact() {
      return LunarUtil.GAN[this._dayGanIndexExact + 1];
    }
    getDayGanExact2() {
      return LunarUtil.GAN[this._dayGanIndexExact2 + 1];
    }
    getDayZhi() {
      return LunarUtil.ZHI[this._dayZhiIndex + 1];
    }
    getDayZhiExact() {
      return LunarUtil.ZHI[this._dayZhiIndexExact + 1];
    }
    getDayZhiExact2() {
      return LunarUtil.ZHI[this._dayZhiIndexExact2 + 1];
    }
    getDayInGanZhi() {
      return this.getDayGan() + this.getDayZhi();
    }
    getDayInGanZhiExact() {
      return this.getDayGanExact() + this.getDayZhiExact();
    }
    getDayInGanZhiExact2() {
      return this.getDayGanExact2() + this.getDayZhiExact2();
    }
    getTimeGan() {
      return LunarUtil.GAN[this._timeGanIndex + 1];
    }
    getTimeZhi() {
      return LunarUtil.ZHI[this._timeZhiIndex + 1];
    }
    getTimeInGanZhi() {
      return this.getTimeGan() + this.getTimeZhi();
    }
    getShengxiao() {
      return this.getYearShengXiao();
    }
    getYearShengXiao() {
      return LunarUtil.SHENGXIAO[this._yearZhiIndex + 1];
    }
    getYearShengXiaoByLiChun() {
      return LunarUtil.SHENGXIAO[this._yearZhiIndexByLiChun + 1];
    }
    getYearShengXiaoExact() {
      return LunarUtil.SHENGXIAO[this._yearZhiIndexExact + 1];
    }
    getMonthShengXiao() {
      return LunarUtil.SHENGXIAO[this._monthZhiIndex + 1];
    }
    getMonthShengXiaoExact() {
      return LunarUtil.SHENGXIAO[this._monthZhiIndexExact + 1];
    }
    getDayShengXiao() {
      return LunarUtil.SHENGXIAO[this._dayZhiIndex + 1];
    }
    getTimeShengXiao() {
      return LunarUtil.SHENGXIAO[this._timeZhiIndex + 1];
    }
    getYearInChinese() {
      const y = this._year + "";
      let s = "";
      const zero = "0".charCodeAt(0);
      for (let i = 0, j = y.length; i < j; i++) {
        const n = y.charCodeAt(i);
        s += LunarUtil.NUMBER[n - zero];
      }
      return s;
    }
    getMonthInChinese() {
      return (this._month < 0 ? "\u95F0" : "") + LunarUtil.MONTH[Math.abs(this._month)];
    }
    getDayInChinese() {
      return LunarUtil.DAY[this._day];
    }
    getPengZuGan() {
      return LunarUtil.PENGZU_GAN[this._dayGanIndex + 1];
    }
    getPengZuZhi() {
      return LunarUtil.PENGZU_ZHI[this._dayZhiIndex + 1];
    }
    getPositionXi() {
      return this.getDayPositionXi();
    }
    getPositionXiDesc() {
      return this.getDayPositionXiDesc();
    }
    getPositionYangGui() {
      return this.getDayPositionYangGui();
    }
    getPositionYangGuiDesc() {
      return this.getDayPositionYangGuiDesc();
    }
    getPositionYinGui() {
      return this.getDayPositionYinGui();
    }
    getPositionYinGuiDesc() {
      return this.getDayPositionYinGuiDesc();
    }
    getPositionFu() {
      return this.getDayPositionFu();
    }
    getPositionFuDesc() {
      return this.getDayPositionFuDesc();
    }
    getPositionCai() {
      return this.getDayPositionCai();
    }
    getPositionCaiDesc() {
      return this.getDayPositionCaiDesc();
    }
    getDayPositionXi() {
      return LunarUtil.POSITION_XI[this._dayGanIndex + 1];
    }
    getDayPositionXiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getDayPositionXi()];
      return v ? v : "";
    }
    getDayPositionYangGui() {
      return LunarUtil.POSITION_YANG_GUI[this._dayGanIndex + 1];
    }
    getDayPositionYangGuiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getDayPositionYangGui()];
      return v ? v : "";
    }
    getDayPositionYinGui() {
      return LunarUtil.POSITION_YIN_GUI[this._dayGanIndex + 1];
    }
    getDayPositionYinGuiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getDayPositionYinGui()];
      return v ? v : "";
    }
    getDayPositionFu(sect = 2) {
      return (1 === sect ? LunarUtil.POSITION_FU : LunarUtil.POSITION_FU_2)[this._dayGanIndex + 1];
    }
    getDayPositionFuDesc(sect = 2) {
      const v = LunarUtil.POSITION_DESC[this.getDayPositionFu(sect)];
      return v ? v : "";
    }
    getDayPositionCai() {
      return LunarUtil.POSITION_CAI[this._dayGanIndex + 1];
    }
    getDayPositionCaiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getDayPositionCai()];
      return v ? v : "";
    }
    getTimePositionXi() {
      return LunarUtil.POSITION_XI[this._timeGanIndex + 1];
    }
    getTimePositionXiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getTimePositionXi()];
      return v ? v : "";
    }
    getTimePositionYangGui() {
      return LunarUtil.POSITION_YANG_GUI[this._timeGanIndex + 1];
    }
    getTimePositionYangGuiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getTimePositionYangGui()];
      return v ? v : "";
    }
    getTimePositionYinGui() {
      return LunarUtil.POSITION_YIN_GUI[this._timeGanIndex + 1];
    }
    getTimePositionYinGuiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getTimePositionYinGui()];
      return v ? v : "";
    }
    getTimePositionFu(sect = 2) {
      return (1 === sect ? LunarUtil.POSITION_FU : LunarUtil.POSITION_FU_2)[this._timeGanIndex + 1];
    }
    getTimePositionFuDesc(sect = 2) {
      const v = LunarUtil.POSITION_DESC[this.getTimePositionFu(sect)];
      return v ? v : "";
    }
    getTimePositionCai() {
      return LunarUtil.POSITION_CAI[this._timeGanIndex + 1];
    }
    getTimePositionCaiDesc() {
      const v = LunarUtil.POSITION_DESC[this.getTimePositionCai()];
      return v ? v : "";
    }
    getYearPositionTaiSui(sect = 2) {
      let yearZhiIndex = this._yearZhiIndexByLiChun;
      switch (sect) {
        case 1:
          yearZhiIndex = this._yearZhiIndex;
          break;
        case 3:
          yearZhiIndex = this._yearZhiIndexExact;
          break;
      }
      return LunarUtil.POSITION_TAI_SUI_YEAR[yearZhiIndex];
    }
    getYearPositionTaiSuiDesc(sect = 2) {
      return LunarUtil.POSITION_DESC[this.getYearPositionTaiSui(sect)];
    }
    getMonthPositionTaiSui(sect = 2) {
      let monthZhiIndex = this._monthZhiIndex;
      let monthGanIndex = this._monthGanIndex;
      if (3 === sect) {
        monthZhiIndex = this._monthZhiIndexExact;
        monthGanIndex = this._monthGanIndexExact;
      }
      let m = monthZhiIndex - LunarUtil.BASE_MONTH_ZHI_INDEX;
      if (m < 0) {
        m += 12;
      }
      return [I18n.getMessage("bg.gen"), LunarUtil.POSITION_GAN[monthGanIndex], I18n.getMessage("bg.kun"), I18n.getMessage("bg.xun")][m % 4];
    }
    getMonthPositionTaiSuiDesc(sect = 2) {
      return LunarUtil.POSITION_DESC[this.getMonthPositionTaiSui(sect)];
    }
    getDayPositionTaiSui(sect = 2) {
      let dayInGanZhi = this.getDayInGanZhiExact2();
      let yearZhiIndex = this._yearZhiIndexByLiChun;
      switch (sect) {
        case 1:
          dayInGanZhi = this.getDayInGanZhi();
          yearZhiIndex = this._yearZhiIndex;
          break;
        case 3:
          dayInGanZhi = this.getDayInGanZhi();
          yearZhiIndex = this._yearZhiIndexExact;
          break;
      }
      if ([I18n.getMessage("jz.jiaZi"), I18n.getMessage("jz.yiChou"), I18n.getMessage("jz.bingYin"), I18n.getMessage("jz.dingMao"), I18n.getMessage("jz.wuChen"), I18n.getMessage("jz.jiSi")].join(",").indexOf(dayInGanZhi) > -1) {
        return I18n.getMessage("bg.zhen");
      } else if ([I18n.getMessage("jz.bingZi"), I18n.getMessage("jz.dingChou"), I18n.getMessage("jz.wuYin"), I18n.getMessage("jz.jiMao"), I18n.getMessage("jz.gengChen"), I18n.getMessage("jz.xinSi")].join(",").indexOf(dayInGanZhi) > -1) {
        return I18n.getMessage("bg.li");
      } else if ([I18n.getMessage("jz.wuZi"), I18n.getMessage("jz.jiChou"), I18n.getMessage("jz.gengYin"), I18n.getMessage("jz.xinMao"), I18n.getMessage("jz.renChen"), I18n.getMessage("jz.guiSi")].join(",").indexOf(dayInGanZhi) > -1) {
        return I18n.getMessage("ps.center");
      } else if ([I18n.getMessage("jz.gengZi"), I18n.getMessage("jz.xinChou"), I18n.getMessage("jz.renYin"), I18n.getMessage("jz.guiMao"), I18n.getMessage("jz.jiaChen"), I18n.getMessage("jz.yiSi")].join(",").indexOf(dayInGanZhi) > -1) {
        return I18n.getMessage("bg.dui");
      } else if ([I18n.getMessage("jz.renZi"), I18n.getMessage("jz.guiChou"), I18n.getMessage("jz.jiaYin"), I18n.getMessage("jz.yiMao"), I18n.getMessage("jz.bingChen"), I18n.getMessage("jz.dingSi")].join(",").indexOf(dayInGanZhi) > -1) {
        return I18n.getMessage("bg.kan");
      }
      return LunarUtil.POSITION_TAI_SUI_YEAR[yearZhiIndex];
    }
    getDayPositionTaiSuiDesc(sect = 2) {
      return LunarUtil.POSITION_DESC[this.getDayPositionTaiSui(sect)];
    }
    getChong() {
      return this.getDayChong();
    }
    getChongGan() {
      return this.getDayChongGan();
    }
    getChongGanTie() {
      return this.getDayChongGanTie();
    }
    getChongShengXiao() {
      return this.getDayChongShengXiao();
    }
    getChongDesc() {
      return this.getDayChongDesc();
    }
    getSha() {
      return this.getDaySha();
    }
    getDayChong() {
      return LunarUtil.CHONG[this._dayZhiIndex];
    }
    getDayChongGan() {
      return LunarUtil.CHONG_GAN[this._dayGanIndex];
    }
    getDayChongGanTie() {
      return LunarUtil.CHONG_GAN_TIE[this._dayGanIndex];
    }
    getDayChongShengXiao() {
      const chong = this.getChong();
      for (let i = 0, j = LunarUtil.ZHI.length; i < j; i++) {
        if (LunarUtil.ZHI[i] === chong) {
          return LunarUtil.SHENGXIAO[i];
        }
      }
      return "";
    }
    getDayChongDesc() {
      return "(" + this.getDayChongGan() + this.getDayChong() + ")" + this.getDayChongShengXiao();
    }
    getDaySha() {
      const v = LunarUtil.SHA[this.getDayZhi()];
      return v ? v : "";
    }
    getTimeChong() {
      return LunarUtil.CHONG[this._timeZhiIndex];
    }
    getTimeChongGan() {
      return LunarUtil.CHONG_GAN[this._timeGanIndex];
    }
    getTimeChongGanTie() {
      return LunarUtil.CHONG_GAN_TIE[this._timeGanIndex];
    }
    getTimeChongShengXiao() {
      const chong = this.getTimeChong();
      for (let i = 0, j = LunarUtil.ZHI.length; i < j; i++) {
        if (LunarUtil.ZHI[i] === chong) {
          return LunarUtil.SHENGXIAO[i];
        }
      }
      return "";
    }
    getTimeChongDesc() {
      return "(" + this.getTimeChongGan() + this.getTimeChong() + ")" + this.getTimeChongShengXiao();
    }
    getTimeSha() {
      const v = LunarUtil.SHA[this.getTimeZhi()];
      return v ? v : "";
    }
    getYearNaYin() {
      const v = LunarUtil.NAYIN[this.getYearInGanZhi()];
      return v ? v : "";
    }
    getMonthNaYin() {
      const v = LunarUtil.NAYIN[this.getMonthInGanZhi()];
      return v ? v : "";
    }
    getDayNaYin() {
      const v = LunarUtil.NAYIN[this.getDayInGanZhi()];
      return v ? v : "";
    }
    getTimeNaYin() {
      const v = LunarUtil.NAYIN[this.getTimeInGanZhi()];
      return v ? v : "";
    }
    getSeason() {
      return LunarUtil.SEASON[Math.abs(this._month)];
    }
    static _convertJieQi(name) {
      let jq = name;
      if ("DONG_ZHI" === jq) {
        jq = I18n.getMessage("jq.dongZhi");
      } else if ("DA_HAN" === jq) {
        jq = I18n.getMessage("jq.daHan");
      } else if ("XIAO_HAN" === jq) {
        jq = I18n.getMessage("jq.xiaoHan");
      } else if ("LI_CHUN" === jq) {
        jq = I18n.getMessage("jq.liChun");
      } else if ("DA_XUE" === jq) {
        jq = I18n.getMessage("jq.daXue");
      } else if ("YU_SHUI" === jq) {
        jq = I18n.getMessage("jq.yuShui");
      } else if ("JING_ZHE" === jq) {
        jq = I18n.getMessage("jq.jingZhe");
      }
      return jq;
    }
    checkLang() {
      const lang = I18n.getLanguage();
      if (this._lang != lang) {
        for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i++) {
          const newKey = LunarUtil.JIE_QI_IN_USE[i];
          const oldKey = this._jieQiList[i];
          const value = this._jieQi[oldKey];
          this._jieQiList[i] = newKey;
          this._jieQi[newKey] = value;
        }
        this._lang = lang;
      }
    }
    getJie() {
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i += 2) {
        const key = LunarUtil.JIE_QI_IN_USE[i];
        const d = this.getJieQiSolar(key);
        if (d && d.getYear() === this._solar.getYear() && d.getMonth() === this._solar.getMonth() && d.getDay() === this._solar.getDay()) {
          return _Lunar._convertJieQi(key);
        }
      }
      return "";
    }
    getQi() {
      for (let i = 1, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i += 2) {
        const key = LunarUtil.JIE_QI_IN_USE[i];
        const d = this.getJieQiSolar(key);
        if (d && d.getYear() === this._solar.getYear() && d.getMonth() === this._solar.getMonth() && d.getDay() === this._solar.getDay()) {
          return _Lunar._convertJieQi(key);
        }
      }
      return "";
    }
    getJieQi() {
      let name = "";
      const keys = Object.keys(this._jieQi);
      for (let i = 0, j = keys.length; i < j; i++) {
        const k = keys[i];
        const d = this._jieQi[k];
        if (d.getYear() == this._solar.getYear() && d.getMonth() == this._solar.getMonth() && d.getDay() == this._solar.getDay()) {
          name = k;
          break;
        }
      }
      return _Lunar._convertJieQi(name);
    }
    getWeek() {
      return this._weekIndex;
    }
    getWeekInChinese() {
      return SolarUtil.WEEK[this.getWeek()];
    }
    getXiu() {
      const v = LunarUtil.XIU[this.getDayZhi() + this.getWeek()];
      return v ? v : "";
    }
    getXiuLuck() {
      const v = LunarUtil.XIU_LUCK[this.getXiu()];
      return v ? v : "";
    }
    getXiuSong() {
      const v = LunarUtil.XIU_SONG[this.getXiu()];
      return v ? v : "";
    }
    getZheng() {
      const v = LunarUtil.ZHENG[this.getXiu()];
      return v ? v : "";
    }
    getAnimal() {
      const v = LunarUtil.ANIMAL[this.getXiu()];
      return v ? v : "";
    }
    getGong() {
      const v = LunarUtil.GONG[this.getXiu()];
      return v ? v : "";
    }
    getShou() {
      const v = LunarUtil.SHOU[this.getGong()];
      return v ? v : "";
    }
    getFestivals() {
      const l = [];
      const f = LunarUtil.FESTIVAL[this._month + "-" + this._day];
      if (f) {
        l.push(f);
      }
      if (Math.abs(this._month) == 12 && this._day >= 29 && this._year != this.next(1).getYear()) {
        l.push(I18n.getMessage("jr.chuXi"));
      }
      return l;
    }
    getOtherFestivals() {
      const l = [];
      const fs = LunarUtil.OTHER_FESTIVAL[this._month + "-" + this._day];
      if (fs) {
        fs.forEach((f) => {
          l.push(f);
        });
      }
      let jq = this.getJieQiSolar(I18n.getMessage("jq.qingMing"));
      const solarYmd = this._solar.toYmd();
      if (solarYmd === jq.next(-1).toYmd()) {
        l.push("\u5BD2\u98DF\u8282");
      }
      jq = this.getJieQiSolar(I18n.getMessage("jq.liChun"));
      let offset = 4 - jq.getLunar().getDayGanIndex();
      if (offset < 0) {
        offset += 10;
      }
      if (solarYmd === jq.next(offset + 40).toYmd()) {
        l.push("\u6625\u793E");
      }
      jq = this.getJieQiSolar(I18n.getMessage("jq.liQiu"));
      offset = 4 - jq.getLunar().getDayGanIndex();
      if (offset < 0) {
        offset += 10;
      }
      if (solarYmd === jq.next(offset + 40).toYmd()) {
        l.push("\u79CB\u793E");
      }
      return l;
    }
    getBaZi() {
      const bz = this.getEightChar();
      const l = [];
      l.push(bz.getYear());
      l.push(bz.getMonth());
      l.push(bz.getDay());
      l.push(bz.getTime());
      return l;
    }
    getBaZiWuXing() {
      const bz = this.getEightChar();
      const l = [];
      l.push(bz.getYearWuXing());
      l.push(bz.getMonthWuXing());
      l.push(bz.getDayWuXing());
      l.push(bz.getTimeWuXing());
      return l;
    }
    getBaZiNaYin() {
      const bz = this.getEightChar();
      const l = [];
      l.push(bz.getYearNaYin());
      l.push(bz.getMonthNaYin());
      l.push(bz.getDayNaYin());
      l.push(bz.getTimeNaYin());
      return l;
    }
    getBaZiShiShenGan() {
      const bz = this.getEightChar();
      const l = [];
      l.push(bz.getYearShiShenGan());
      l.push(bz.getMonthShiShenGan());
      l.push(bz.getDayShiShenGan());
      l.push(bz.getTimeShiShenGan());
      return l;
    }
    getBaZiShiShenZhi() {
      const bz = this.getEightChar();
      const l = [];
      l.push(bz.getYearShiShenZhi()[0]);
      l.push(bz.getMonthShiShenZhi()[0]);
      l.push(bz.getDayShiShenZhi()[0]);
      l.push(bz.getTimeShiShenZhi()[0]);
      return l;
    }
    getBaZiShiShenYearZhi() {
      return this.getEightChar().getYearShiShenZhi();
    }
    getBaZiShiShenMonthZhi() {
      return this.getEightChar().getMonthShiShenZhi();
    }
    getBaZiShiShenDayZhi() {
      return this.getEightChar().getDayShiShenZhi();
    }
    getBaZiShiShenTimeZhi() {
      return this.getEightChar().getTimeShiShenZhi();
    }
    getZhiXing() {
      let offset = this._dayZhiIndex - this._monthZhiIndex;
      if (offset < 0) {
        offset += 12;
      }
      return LunarUtil.ZHI_XING[offset + 1];
    }
    getDayTianShen() {
      const monthZhi = this.getMonthZhi();
      const offset = LunarUtil.ZHI_TIAN_SHEN_OFFSET[monthZhi];
      if (offset == void 0) {
        return "";
      }
      return LunarUtil.TIAN_SHEN[(this._dayZhiIndex + offset) % 12 + 1];
    }
    getTimeTianShen() {
      const dayZhi = this.getDayZhiExact();
      const offset = LunarUtil.ZHI_TIAN_SHEN_OFFSET[dayZhi];
      if (offset == void 0) {
        return "";
      }
      return LunarUtil.TIAN_SHEN[(this._timeZhiIndex + offset) % 12 + 1];
    }
    getDayTianShenType() {
      const v = LunarUtil.TIAN_SHEN_TYPE[this.getDayTianShen()];
      return v ? v : "";
    }
    getTimeTianShenType() {
      const v = LunarUtil.TIAN_SHEN_TYPE[this.getTimeTianShen()];
      return v ? v : "";
    }
    getDayTianShenLuck() {
      const v = LunarUtil.TIAN_SHEN_TYPE_LUCK[this.getDayTianShenType()];
      return v ? v : "";
    }
    getTimeTianShenLuck() {
      const v = LunarUtil.TIAN_SHEN_TYPE_LUCK[this.getTimeTianShenType()];
      return v ? v : "";
    }
    getDayPositionTai() {
      return LunarUtil.POSITION_TAI_DAY[LunarUtil.getJiaZiIndex(this.getDayInGanZhi())];
    }
    getMonthPositionTai() {
      const m = this._month;
      if (m < 0) {
        return "";
      }
      return LunarUtil.POSITION_TAI_MONTH[m - 1];
    }
    getDayYi(sect = 1) {
      return LunarUtil.getDayYi(2 == sect ? this.getMonthInGanZhiExact() : this.getMonthInGanZhi(), this.getDayInGanZhi());
    }
    getDayJi(sect = 1) {
      return LunarUtil.getDayJi(2 == sect ? this.getMonthInGanZhiExact() : this.getMonthInGanZhi(), this.getDayInGanZhi());
    }
    getDayJiShen() {
      return LunarUtil.getDayJiShen(this.getMonthZhiIndex(), this.getDayInGanZhi());
    }
    getDayXiongSha() {
      return LunarUtil.getDayXiongSha(this.getMonthZhiIndex(), this.getDayInGanZhi());
    }
    getTimeYi() {
      return LunarUtil.getTimeYi(this.getDayInGanZhiExact(), this.getTimeInGanZhi());
    }
    getTimeJi() {
      return LunarUtil.getTimeJi(this.getDayInGanZhiExact(), this.getTimeInGanZhi());
    }
    getYueXiang() {
      return LunarUtil.YUE_XIANG[this._day];
    }
    _getYearNineStar(yearInGanZhi) {
      const indexExact = LunarUtil.getJiaZiIndex(yearInGanZhi) + 1;
      const index = LunarUtil.getJiaZiIndex(this.getYearInGanZhi()) + 1;
      let yearOffset = indexExact - index;
      if (yearOffset > 1) {
        yearOffset -= 60;
      } else if (yearOffset < -1) {
        yearOffset += 60;
      }
      const yuan = Math.floor((this._year + yearOffset + 2696) / 60) % 3;
      let offset = (62 + yuan * 3 - indexExact) % 9;
      if (0 === offset) {
        offset = 9;
      }
      return NineStar.fromIndex(offset - 1);
    }
    getYearNineStar(sect = 2) {
      switch (sect) {
        case 1:
          return this._getYearNineStar(this.getYearInGanZhi());
        case 3:
          return this._getYearNineStar(this.getYearInGanZhiExact());
      }
      return this._getYearNineStar(this.getYearInGanZhiByLiChun());
    }
    getMonthNineStar(sect = 2) {
      let yearZhiIndex = this._yearZhiIndexByLiChun;
      let monthZhiIndex = this._monthZhiIndex;
      switch (sect) {
        case 1:
          yearZhiIndex = this._yearZhiIndex;
          monthZhiIndex = this._monthZhiIndex;
          break;
        case 3:
          yearZhiIndex = this._yearZhiIndexExact;
          monthZhiIndex = this._monthZhiIndexExact;
          break;
      }
      let n = 27 - yearZhiIndex % 3 * 3;
      if (monthZhiIndex < LunarUtil.BASE_MONTH_ZHI_INDEX) {
        n -= 3;
      }
      return NineStar.fromIndex((n - monthZhiIndex) % 9);
    }
    getJieQiSolar(name) {
      this.checkLang();
      return this._jieQi[name];
    }
    getDayNineStar() {
      const solarYmd = this._solar.toYmd();
      const dongZhi = this.getJieQiSolar(I18n.getMessage("jq.dongZhi"));
      const dongZhi2 = this.getJieQiSolar("DONG_ZHI");
      const xiaZhi = this.getJieQiSolar(I18n.getMessage("jq.xiaZhi"));
      const dongZhiIndex = LunarUtil.getJiaZiIndex(dongZhi.getLunar().getDayInGanZhi());
      const dongZhiIndex2 = LunarUtil.getJiaZiIndex(dongZhi2.getLunar().getDayInGanZhi());
      const xiaZhiIndex = LunarUtil.getJiaZiIndex(xiaZhi.getLunar().getDayInGanZhi());
      const solarShunBai = dongZhi.next(dongZhiIndex > 29 ? 60 - dongZhiIndex : -dongZhiIndex);
      const solarShunBai2 = dongZhi2.next(dongZhiIndex2 > 29 ? 60 - dongZhiIndex2 : -dongZhiIndex2);
      const solarNiZi = xiaZhi.next(xiaZhiIndex > 29 ? 60 - xiaZhiIndex : -xiaZhiIndex);
      const solarShunBaiYmd = solarShunBai.toYmd();
      const solarShunBaiYmd2 = solarShunBai2.toYmd();
      const solarNiZiYmd = solarNiZi.toYmd();
      let offset = 0;
      if (solarYmd >= solarShunBaiYmd && solarYmd < solarNiZiYmd) {
        offset = this._solar.subtract(solarShunBai) % 9;
      } else if (solarYmd >= solarNiZiYmd && solarYmd < solarShunBaiYmd2) {
        offset = 8 - this._solar.subtract(solarNiZi) % 9;
      } else if (solarYmd >= solarShunBaiYmd2) {
        offset = this._solar.subtract(solarShunBai2) % 9;
      } else if (solarYmd < solarShunBaiYmd) {
        offset = (8 + solarShunBai.subtract(this._solar)) % 9;
      }
      return NineStar.fromIndex(offset);
    }
    getTimeNineStar() {
      const solarYmd = this._solar.toYmd();
      let asc = false;
      if (solarYmd >= this.getJieQiSolar(I18n.getMessage("jq.dongZhi")).toYmd() && solarYmd < this.getJieQiSolar(I18n.getMessage("jq.xiaZhi")).toYmd()) {
        asc = true;
      } else if (solarYmd >= this.getJieQiSolar("DONG_ZHI").toYmd()) {
        asc = true;
      }
      const offset = asc ? [0, 3, 6] : [8, 5, 2];
      const start = offset[this.getDayZhiIndex() % 3];
      const index = asc ? start + this._timeZhiIndex : start + 9 - this._timeZhiIndex;
      return NineStar.fromIndex(index % 9);
    }
    getSolar() {
      return this._solar;
    }
    getJieQiTable() {
      this.checkLang();
      return this._jieQi;
    }
    getJieQiList() {
      return this._jieQiList;
    }
    getNextJie(wholeDay = false) {
      const conditions = [];
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length / 2; i < j; i++) {
        conditions.push(LunarUtil.JIE_QI_IN_USE[i * 2]);
      }
      return this.getNearJieQi(true, conditions, wholeDay);
    }
    getPrevJie(wholeDay = false) {
      const conditions = [];
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length / 2; i < j; i++) {
        conditions.push(LunarUtil.JIE_QI_IN_USE[i * 2]);
      }
      return this.getNearJieQi(false, conditions, wholeDay);
    }
    getNextQi(wholeDay = false) {
      const conditions = [];
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length / 2; i < j; i++) {
        conditions.push(LunarUtil.JIE_QI_IN_USE[i * 2 + 1]);
      }
      return this.getNearJieQi(true, conditions, wholeDay);
    }
    getPrevQi(wholeDay = false) {
      const conditions = [];
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length / 2; i < j; i++) {
        conditions.push(LunarUtil.JIE_QI_IN_USE[i * 2 + 1]);
      }
      return this.getNearJieQi(false, conditions, wholeDay);
    }
    getNextJieQi(wholeDay = false) {
      return this.getNearJieQi(true, [], wholeDay);
    }
    getPrevJieQi(wholeDay = false) {
      return this.getNearJieQi(false, [], wholeDay);
    }
    getNearJieQi(forward, conditions, wholeDay) {
      let name = "";
      let near = null;
      const filters = {};
      let filter = false;
      if (conditions) {
        for (let i = 0, j = conditions.length; i < j; i++) {
          filters[conditions[i]] = true;
          filter = true;
        }
      }
      const today = wholeDay ? this._solar.toYmd() : this._solar.toYmdHms();
      const keys = Object.keys(this._jieQi);
      for (let i = 0, j = keys.length; i < j; i++) {
        const key = keys[i];
        const solar = this._jieQi[key];
        const jq = _Lunar._convertJieQi(key);
        if (filter) {
          if (!filters[jq]) {
            continue;
          }
        }
        const day = wholeDay ? solar.toYmd() : solar.toYmdHms();
        if (forward) {
          if (day <= today) {
            continue;
          }
          if (null == near) {
            name = jq;
            near = solar;
          } else {
            const nearDay = wholeDay ? near.toYmd() : near.toYmdHms();
            if (day < nearDay) {
              name = jq;
              near = solar;
            }
          }
        } else {
          if (day > today) {
            continue;
          }
          if (null == near) {
            name = jq;
            near = solar;
          } else {
            const nearDay = wholeDay ? near.toYmd() : near.toYmdHms();
            if (day > nearDay) {
              name = jq;
              near = solar;
            }
          }
        }
      }
      return new JieQi(name, near);
    }
    getCurrentJieQi() {
      const keys = Object.keys(this._jieQi);
      for (let i = 0, j = keys.length; i < j; i++) {
        const k = keys[i];
        const d = this._jieQi[k];
        if (d.getYear() == this._solar.getYear() && d.getMonth() == this._solar.getMonth() && d.getDay() == this._solar.getDay()) {
          return new JieQi(_Lunar._convertJieQi(k), d);
        }
      }
      return null;
    }
    getCurrentJie() {
      for (let i = 0, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i += 2) {
        const key = LunarUtil.JIE_QI_IN_USE[i];
        const d = this.getJieQiSolar(key);
        if (d && d.getYear() === this._solar.getYear() && d.getMonth() === this._solar.getMonth() && d.getDay() === this._solar.getDay()) {
          return new JieQi(_Lunar._convertJieQi(key), d);
        }
      }
      return null;
    }
    getCurrentQi() {
      for (let i = 1, j = LunarUtil.JIE_QI_IN_USE.length; i < j; i += 2) {
        const key = LunarUtil.JIE_QI_IN_USE[i];
        const d = this.getJieQiSolar(key);
        if (d && d.getYear() === this._solar.getYear() && d.getMonth() === this._solar.getMonth() && d.getDay() === this._solar.getDay()) {
          return new JieQi(_Lunar._convertJieQi(key), d);
        }
      }
      return null;
    }
    getEightChar() {
      return this._eightChar;
    }
    next(days) {
      return this._solar.next(days).getLunar();
    }
    getYearXun() {
      return LunarUtil.getXun(this.getYearInGanZhi());
    }
    getMonthXun() {
      return LunarUtil.getXun(this.getMonthInGanZhi());
    }
    getDayXun() {
      return LunarUtil.getXun(this.getDayInGanZhi());
    }
    getTimeXun() {
      return LunarUtil.getXun(this.getTimeInGanZhi());
    }
    getYearXunByLiChun() {
      return LunarUtil.getXun(this.getYearInGanZhiByLiChun());
    }
    getYearXunExact() {
      return LunarUtil.getXun(this.getYearInGanZhiExact());
    }
    getMonthXunExact() {
      return LunarUtil.getXun(this.getMonthInGanZhiExact());
    }
    getDayXunExact() {
      return LunarUtil.getXun(this.getDayInGanZhiExact());
    }
    getDayXunExact2() {
      return LunarUtil.getXun(this.getDayInGanZhiExact2());
    }
    getYearXunKong() {
      return LunarUtil.getXunKong(this.getYearInGanZhi());
    }
    getMonthXunKong() {
      return LunarUtil.getXunKong(this.getMonthInGanZhi());
    }
    getDayXunKong() {
      return LunarUtil.getXunKong(this.getDayInGanZhi());
    }
    getTimeXunKong() {
      return LunarUtil.getXunKong(this.getTimeInGanZhi());
    }
    getYearXunKongByLiChun() {
      return LunarUtil.getXunKong(this.getYearInGanZhiByLiChun());
    }
    getYearXunKongExact() {
      return LunarUtil.getXunKong(this.getYearInGanZhiExact());
    }
    getMonthXunKongExact() {
      return LunarUtil.getXunKong(this.getMonthInGanZhiExact());
    }
    getDayXunKongExact() {
      return LunarUtil.getXunKong(this.getDayInGanZhiExact());
    }
    getDayXunKongExact2() {
      return LunarUtil.getXunKong(this.getDayInGanZhiExact2());
    }
    toString() {
      return this.getYearInChinese() + "\u5E74" + this.getMonthInChinese() + "\u6708" + this.getDayInChinese();
    }
    toFullString() {
      let s = this.toString();
      s += " " + this.getYearInGanZhi() + "(" + this.getYearShengXiao() + ")\u5E74";
      s += " " + this.getMonthInGanZhi() + "(" + this.getMonthShengXiao() + ")\u6708";
      s += " " + this.getDayInGanZhi() + "(" + this.getDayShengXiao() + ")\u65E5";
      s += " " + this.getTimeZhi() + "(" + this.getTimeShengXiao() + ")\u65F6";
      s += " \u7EB3\u97F3[" + this.getYearNaYin() + " " + this.getMonthNaYin() + " " + this.getDayNaYin() + " " + this.getTimeNaYin() + "]";
      s += " \u661F\u671F" + this.getWeekInChinese();
      this.getFestivals().forEach((f) => {
        s += " (" + f + ")";
      });
      this.getOtherFestivals().forEach((f) => {
        s += " (" + f + ")";
      });
      const jq = this.getJieQi();
      if (jq.length > 0) {
        s += " [" + jq + "]";
      }
      s += " " + this.getGong() + "\u65B9" + this.getShou();
      s += " \u661F\u5BBF[" + this.getXiu() + this.getZheng() + this.getAnimal() + "](" + this.getXiuLuck() + ")";
      s += " \u5F6D\u7956\u767E\u5FCC[" + this.getPengZuGan() + " " + this.getPengZuZhi() + "]";
      s += " \u559C\u795E\u65B9\u4F4D[" + this.getDayPositionXi() + "](" + this.getDayPositionXiDesc() + ")";
      s += " \u9633\u8D35\u795E\u65B9\u4F4D[" + this.getDayPositionYangGui() + "](" + this.getDayPositionYangGuiDesc() + ")";
      s += " \u9634\u8D35\u795E\u65B9\u4F4D[" + this.getDayPositionYinGui() + "](" + this.getDayPositionYinGuiDesc() + ")";
      s += " \u798F\u795E\u65B9\u4F4D[" + this.getDayPositionFu() + "](" + this.getDayPositionFuDesc() + ")";
      s += " \u8D22\u795E\u65B9\u4F4D[" + this.getDayPositionCai() + "](" + this.getDayPositionCaiDesc() + ")";
      s += " \u51B2[" + this.getDayChongDesc() + "]";
      s += " \u715E[" + this.getDaySha() + "]";
      return s;
    }
    getShuJiu() {
      const currentDay = Solar.fromYmd(this._solar.getYear(), this._solar.getMonth(), this._solar.getDay());
      let start = this.getJieQiSolar("DONG_ZHI");
      let startDay = Solar.fromYmd(start.getYear(), start.getMonth(), start.getDay());
      if (currentDay.isBefore(startDay)) {
        start = this.getJieQiSolar(I18n.getMessage("jq.dongZhi"));
        startDay = Solar.fromYmd(start.getYear(), start.getMonth(), start.getDay());
      }
      const endDay = Solar.fromYmd(start.getYear(), start.getMonth(), start.getDay()).next(81);
      if (currentDay.isBefore(startDay) || !currentDay.isBefore(endDay)) {
        return null;
      }
      const days = currentDay.subtract(startDay);
      return new ShuJiu(LunarUtil.NUMBER[Math.floor(days / 9) + 1] + "\u4E5D", days % 9 + 1);
    }
    getFu() {
      const currentDay = Solar.fromYmd(this._solar.getYear(), this._solar.getMonth(), this._solar.getDay());
      const xiaZhi = this.getJieQiSolar(I18n.getMessage("jq.xiaZhi"));
      const liQiu = this.getJieQiSolar(I18n.getMessage("jq.liQiu"));
      let startDay = Solar.fromYmd(xiaZhi.getYear(), xiaZhi.getMonth(), xiaZhi.getDay());
      let add = 6 - xiaZhi.getLunar().getDayGanIndex();
      if (add < 0) {
        add += 10;
      }
      add += 20;
      startDay = startDay.next(add);
      if (currentDay.isBefore(startDay)) {
        return null;
      }
      let days = currentDay.subtract(startDay);
      if (days < 10) {
        return new Fu("\u521D\u4F0F", days + 1);
      }
      startDay = startDay.next(10);
      days = currentDay.subtract(startDay);
      if (days < 10) {
        return new Fu("\u4E2D\u4F0F", days + 1);
      }
      startDay = startDay.next(10);
      const liQiuDay = Solar.fromYmd(liQiu.getYear(), liQiu.getMonth(), liQiu.getDay());
      days = currentDay.subtract(startDay);
      if (liQiuDay.isAfter(startDay)) {
        if (days < 10) {
          return new Fu("\u4E2D\u4F0F", days + 11);
        }
        startDay = startDay.next(10);
        days = currentDay.subtract(startDay);
      }
      if (days < 10) {
        return new Fu("\u672B\u4F0F", days + 1);
      }
      return null;
    }
    getLiuYao() {
      return LunarUtil.LIU_YAO[(Math.abs(this._month) + this._day - 2) % 6];
    }
    getWuHou() {
      const jieQi = this.getPrevJieQi(true);
      const jq = LunarUtil.find(jieQi.getName(), LunarUtil.JIE_QI);
      let index = Math.floor(this._solar.subtract(jieQi.getSolar()) / 5);
      if (index > 2) {
        index = 2;
      }
      return LunarUtil.WU_HOU[(jq.index * 3 + index) % LunarUtil.WU_HOU.length];
    }
    getHou() {
      const jieQi = this.getPrevJieQi(true);
      const days = this._solar.subtract(jieQi.getSolar());
      const max = LunarUtil.HOU.length - 1;
      let offset = Math.floor(days / 5);
      if (offset > max) {
        offset = max;
      }
      return jieQi.getName() + " " + LunarUtil.HOU[offset];
    }
    getDayLu() {
      const gan = LunarUtil.LU[this.getDayGan()];
      const zhi = LunarUtil.LU[this.getDayZhi()];
      let lu = gan + "\u547D\u4E92\u7984";
      if (zhi) {
        lu += " " + zhi + "\u547D\u8FDB\u7984";
      }
      return lu;
    }
    getTime() {
      return LunarTime.fromYmdHms(this._year, this._month, this._day, this._hour, this._minute, this._second);
    }
    getTimes() {
      const l = [];
      l.push(LunarTime.fromYmdHms(this._year, this._month, this._day, 0, 0, 0));
      for (let i = 0; i < 12; i++) {
        l.push(LunarTime.fromYmdHms(this._year, this._month, this._day, (i + 1) * 2 - 1, 0, 0));
      }
      return l;
    }
    getFoto() {
      return Foto.fromLunar(this);
    }
    getTao() {
      return Tao.fromLunar(this);
    }
  };
  var SolarMonth = class _SolarMonth {
    static fromYm(year, month) {
      return new _SolarMonth(year, month);
    }
    static fromDate(date) {
      return _SolarMonth.fromYm(date.getFullYear(), date.getMonth() + 1);
    }
    constructor(year, month) {
      this._year = year;
      this._month = month;
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    next(months) {
      const n = months < 0 ? -1 : 1;
      let m = Math.abs(months);
      let y = this._year + Math.floor(m / 12) * n;
      m = this._month + m % 12 * n;
      if (m > 12) {
        m -= 12;
        y++;
      } else if (m < 1) {
        m += 12;
        y--;
      }
      return _SolarMonth.fromYm(y, m);
    }
    getDays() {
      const l = [];
      const d = Solar.fromYmd(this._year, this._month, 1);
      l.push(d);
      const days = SolarUtil.getDaysOfMonth(this._year, this._month);
      for (let i = 1; i < days; i++) {
        l.push(d.next(i));
      }
      return l;
    }
    getWeeks(start) {
      const l = [];
      let week = SolarWeek.fromYmd(this._year, this._month, 1, start);
      while (true) {
        l.push(week);
        week = week.next(1, false);
        const firstDay = week.getFirstDay();
        if (firstDay.getYear() > this._year || firstDay.getMonth() > this._month) {
          break;
        }
      }
      return l;
    }
    toString() {
      return `${this.getYear()}-${this.getMonth()}`;
    }
    toFullString() {
      return `${this.getYear()}\u5E74${this.getMonth()}\u6708`;
    }
  };
  var _Solar = class {
    static fromYmd(year, month, day) {
      return _Solar.fromYmdHms(year, month, day, 0, 0, 0);
    }
    static fromYmdHms(year, month, day, hour, minute, second) {
      return new _Solar(year, month, day, hour, minute, second);
    }
    static fromDate(date) {
      return _Solar.fromYmdHms(date.getFullYear(), date.getMonth() + 1, date.getDate(), date.getHours(), date.getMinutes(), date.getSeconds());
    }
    static fromJulianDay(julianDay) {
      let d = Math.floor(julianDay + 0.5);
      let f = julianDay + 0.5 - d;
      if (d >= 2299161) {
        const c = Math.floor((d - 186721625e-2) / 36524.25);
        d += 1 + c - Math.floor(c / 4);
      }
      d += 1524;
      let year = Math.floor((d - 122.1) / 365.25);
      d -= Math.floor(365.25 * year);
      let month = Math.floor(d / 30.601);
      d -= Math.floor(30.601 * month);
      let day = d;
      if (month > 13) {
        month -= 13;
        year -= 4715;
      } else {
        month -= 1;
        year -= 4716;
      }
      f *= 24;
      let hour = Math.floor(f);
      f -= hour;
      f *= 60;
      let minute = Math.floor(f);
      f -= minute;
      f *= 60;
      let second = Math.round(f);
      if (second > 59) {
        second -= 60;
        minute++;
      }
      if (minute > 59) {
        minute -= 60;
        hour++;
      }
      if (hour > 23) {
        hour -= 24;
        day += 1;
      }
      return _Solar.fromYmdHms(year, month, day, hour, minute, second);
    }
    static fromBaZi(yearGanZhi, monthGanZhi, dayGanZhi, timeGanZhi, sect = 2, baseYear = 1900) {
      sect = 1 == sect ? 1 : 2;
      const l = [];
      let m = LunarUtil.index(monthGanZhi.substring(1), LunarUtil.ZHI, -1) - 2;
      if (m < 0) {
        m += 12;
      }
      if (((LunarUtil.index(yearGanZhi.substring(0, 1), LunarUtil.GAN, -1) + 1) * 2 + m) % 10 !== LunarUtil.index(monthGanZhi.substring(0, 1), LunarUtil.GAN, -1)) {
        return l;
      }
      let y = LunarUtil.getJiaZiIndex(yearGanZhi) - 57;
      if (y < 0) {
        y += 60;
      }
      y++;
      m *= 2;
      const h = LunarUtil.index(timeGanZhi.substring(1), LunarUtil.ZHI, -1) * 2;
      let hours = [h];
      if (0 == h && 2 == sect) {
        hours = [0, 23];
      }
      const startYear = baseYear - 1;
      const endYear = (/* @__PURE__ */ new Date()).getFullYear();
      while (y <= endYear) {
        if (y >= startYear) {
          const jieQiLunar = Lunar.fromYmd(y, 1, 1);
          const jieQiList = jieQiLunar.getJieQiList();
          const jieQiTable = jieQiLunar.getJieQiTable();
          let solarTime = jieQiTable[jieQiList[4 + m]];
          if (solarTime.getYear() >= baseYear) {
            let d = LunarUtil.getJiaZiIndex(dayGanZhi) - LunarUtil.getJiaZiIndex(solarTime.getLunar().getDayInGanZhiExact2());
            if (d < 0) {
              d += 60;
            }
            if (d > 0) {
              solarTime = solarTime.next(d);
            }
            hours.forEach((hour) => {
              let mi = 0;
              let s = 0;
              if (d == 0 && hour === solarTime.getHour()) {
                mi = solarTime.getMinute();
                s = solarTime.getSecond();
              }
              let solar = _Solar.fromYmdHms(solarTime.getYear(), solarTime.getMonth(), solarTime.getDay(), hour, mi, s);
              if (d === 30) {
                solar = solar.nextHour(-1);
              }
              const lunar = solar.getLunar();
              const dgz = 2 === sect ? lunar.getDayInGanZhiExact2() : lunar.getDayInGanZhiExact();
              if (lunar.getYearInGanZhiExact() === yearGanZhi && lunar.getMonthInGanZhiExact() === monthGanZhi && dgz === dayGanZhi && lunar.getTimeInGanZhi() === timeGanZhi) {
                l.push(solar);
              }
            });
          }
        }
        y += 60;
      }
      return l;
    }
    constructor(year, month, day, hour, minute, second) {
      if (1582 === year && 10 === month) {
        if (day > 4 && day < 15) {
          throw new Error(`wrong solar year ${year} month ${month} day ${day}`);
        }
      }
      if (month < 1 || month > 12) {
        throw new Error(`wrong month ${month}`);
      }
      if (day < 1 || day > 31) {
        throw new Error(`wrong day ${day}`);
      }
      if (hour < 0 || hour > 23) {
        throw new Error(`wrong hour ${hour}`);
      }
      if (minute < 0 || minute > 59) {
        throw new Error(`wrong minute ${minute}`);
      }
      if (second < 0 || second > 59) {
        throw new Error(`wrong second ${second}`);
      }
      this._year = year;
      this._month = month;
      this._day = day;
      this._hour = hour;
      this._minute = minute;
      this._second = second;
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    getDay() {
      return this._day;
    }
    getHour() {
      return this._hour;
    }
    getMinute() {
      return this._minute;
    }
    getSecond() {
      return this._second;
    }
    getWeek() {
      return (Math.floor(this.getJulianDay() + 0.5) + 7000001) % 7;
    }
    getWeekInChinese() {
      return SolarUtil.WEEK[this.getWeek()];
    }
    getSolarWeek(start) {
      return SolarWeek.fromYmd(this._year, this._month, this._day, start);
    }
    isLeapYear() {
      return SolarUtil.isLeapYear(this._year);
    }
    getFestivals() {
      const l = [];
      let f = SolarUtil.FESTIVAL[this._month + "-" + this._day];
      if (f) {
        l.push(f);
      }
      const weeks = Math.ceil(this._day / 7);
      const week = this.getWeek();
      f = SolarUtil.WEEK_FESTIVAL[this._month + "-" + weeks + "-" + week];
      if (f) {
        l.push(f);
      }
      if (this._day + 7 > SolarUtil.getDaysOfMonth(this._year, this._month)) {
        f = SolarUtil.WEEK_FESTIVAL[this._month + "-0-" + week];
        if (f) {
          l.push(f);
        }
      }
      return l;
    }
    getOtherFestivals() {
      const l = [];
      const fs = SolarUtil.OTHER_FESTIVAL[this._month + "-" + this._day];
      if (fs) {
        fs.forEach((f) => {
          l.push(f);
        });
      }
      return l;
    }
    getXingzuo() {
      return this.getXingZuo();
    }
    getXingZuo() {
      let index = 11;
      const y = this._month * 100 + this._day;
      if (y >= 321 && y <= 419) {
        index = 0;
      } else if (y >= 420 && y <= 520) {
        index = 1;
      } else if (y >= 521 && y <= 621) {
        index = 2;
      } else if (y >= 622 && y <= 722) {
        index = 3;
      } else if (y >= 723 && y <= 822) {
        index = 4;
      } else if (y >= 823 && y <= 922) {
        index = 5;
      } else if (y >= 923 && y <= 1023) {
        index = 6;
      } else if (y >= 1024 && y <= 1122) {
        index = 7;
      } else if (y >= 1123 && y <= 1221) {
        index = 8;
      } else if (y >= 1222 || y <= 119) {
        index = 9;
      } else if (y <= 218) {
        index = 10;
      }
      return SolarUtil.XINGZUO[index];
    }
    /**
     * 获取薪资比例(感谢 https://gitee.com/smr1987)
     * @returns 1 | 2 | 3 薪资比例
     */
    getSalaryRate() {
      if (this._month === 1 && this._day === 1) {
        return 3;
      }
      if (this._month === 5 && this._day === 1) {
        return 3;
      }
      if (this._month === 10 && this._day >= 1 && this._day <= 3) {
        return 3;
      }
      const lunar = this.getLunar();
      if (lunar.getMonth() === 1 && lunar.getDay() >= 1 && lunar.getDay() <= 3) {
        return 3;
      }
      if (lunar.getMonth() === 5 && lunar.getDay() === 5) {
        return 3;
      }
      if (lunar.getMonth() === 8 && lunar.getDay() === 15) {
        return 3;
      }
      if ("\u6E05\u660E" === lunar.getJieQi()) {
        return 3;
      }
      const holiday = HolidayUtil.getHoliday(this._year, this._month, this._day);
      if (holiday) {
        if (!holiday.isWork()) {
          return 2;
        }
      } else {
        const week = this.getWeek();
        if (week === 6 || week === 0) {
          return 2;
        }
      }
      return 1;
    }
    toYmd() {
      let y = this._year + "";
      while (y.length < 4) {
        y = "0" + y;
      }
      return [y, (this._month < 10 ? "0" : "") + this._month, (this._day < 10 ? "0" : "") + this._day].join("-");
    }
    toYmdHms() {
      return this.toYmd() + " " + [(this._hour < 10 ? "0" : "") + this._hour, (this._minute < 10 ? "0" : "") + this._minute, (this._second < 10 ? "0" : "") + this._second].join(":");
    }
    toString() {
      return this.toYmd();
    }
    toFullString() {
      let s = this.toYmdHms();
      if (this.isLeapYear()) {
        s += " \u95F0\u5E74";
      }
      s += " \u661F\u671F" + this.getWeekInChinese();
      const festivals = this.getFestivals();
      festivals.forEach((f) => {
        s += " (" + f + ")";
      });
      s += " " + this.getXingZuo() + "\u5EA7";
      return s;
    }
    nextYear(years) {
      const y = this._year + years;
      const m = this._month;
      let d = this._day;
      if (1582 === y && 10 === m) {
        if (d > 4 && d < 15) {
          d += 10;
        }
      } else if (2 === m) {
        if (d > 28) {
          if (!SolarUtil.isLeapYear(y)) {
            d = 28;
          }
        }
      }
      return _Solar.fromYmdHms(y, m, d, this._hour, this._minute, this._second);
    }
    nextMonth(months) {
      const month = SolarMonth.fromYm(this._year, this._month).next(months);
      const y = month.getYear();
      const m = month.getMonth();
      let d = this._day;
      if (1582 === y && 10 === m) {
        if (d > 4 && d < 15) {
          d += 10;
        }
      } else {
        const maxDay = SolarUtil.getDaysOfMonth(y, m);
        if (d > maxDay) {
          d = maxDay;
        }
      }
      return _Solar.fromYmdHms(y, m, d, this._hour, this._minute, this._second);
    }
    nextDay(days) {
      let y = this._year;
      let m = this._month;
      let d = this._day;
      if (1582 === y && 10 === m) {
        if (d > 4) {
          d -= 10;
        }
      }
      if (days > 0) {
        d += days;
        let daysInMonth = SolarUtil.getDaysOfMonth(y, m);
        while (d > daysInMonth) {
          d -= daysInMonth;
          m++;
          if (m > 12) {
            m = 1;
            y++;
          }
          daysInMonth = SolarUtil.getDaysOfMonth(y, m);
        }
      } else if (days < 0) {
        while (d + days <= 0) {
          m--;
          if (m < 1) {
            m = 12;
            y--;
          }
          d += SolarUtil.getDaysOfMonth(y, m);
        }
        d += days;
      }
      if (1582 === y && 10 === m) {
        if (d > 4) {
          d += 10;
        }
      }
      return _Solar.fromYmdHms(y, m, d, this._hour, this._minute, this._second);
    }
    next(days, onlyWorkday = false) {
      if (onlyWorkday) {
        let solar = _Solar.fromYmdHms(this._year, this._month, this._day, this._hour, this._minute, this._second);
        if (days !== 0) {
          let rest = Math.abs(days);
          const add = days < 1 ? -1 : 1;
          while (rest > 0) {
            solar = solar.next(add);
            let work = true;
            const holiday = HolidayUtil.getHoliday(solar.getYear(), solar.getMonth(), solar.getDay());
            if (!holiday) {
              const week = solar.getWeek();
              if (0 === week || 6 === week) {
                work = false;
              }
            } else {
              work = holiday.isWork();
            }
            if (work) {
              rest -= 1;
            }
          }
        }
        return solar;
      } else {
        return this.nextDay(days);
      }
    }
    nextHour(hours) {
      const h = this._hour + hours;
      const n = h < 0 ? -1 : 1;
      let hour = Math.abs(h);
      let days = Math.floor(hour / 24) * n;
      hour = hour % 24 * n;
      if (hour < 0) {
        hour += 24;
        days--;
      }
      const solar = this.next(days);
      return _Solar.fromYmdHms(solar.getYear(), solar.getMonth(), solar.getDay(), hour, solar.getMinute(), solar.getSecond());
    }
    getLunar() {
      return Lunar.fromSolar(this);
    }
    getJulianDay() {
      let y = this._year;
      let m = this._month;
      const d = this._day + ((this._second / 60 + this._minute) / 60 + this._hour) / 24;
      let n = 0;
      let g = false;
      if (y * 372 + m * 31 + Math.floor(d) >= 588829) {
        g = true;
      }
      if (m <= 2) {
        m += 12;
        y--;
      }
      if (g) {
        n = Math.floor(y / 100);
        n = 2 - n + Math.floor(n / 4);
      }
      return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + n - 1524.5;
    }
    isBefore(solar) {
      if (this._year > solar.getYear()) {
        return false;
      }
      if (this._year < solar.getYear()) {
        return true;
      }
      if (this._month > solar.getMonth()) {
        return false;
      }
      if (this._month < solar.getMonth()) {
        return true;
      }
      if (this._day > solar.getDay()) {
        return false;
      }
      if (this._day < solar.getDay()) {
        return true;
      }
      if (this._hour > solar.getHour()) {
        return false;
      }
      if (this._hour < solar.getHour()) {
        return true;
      }
      if (this._minute > solar.getMinute()) {
        return false;
      }
      if (this._minute < solar.getMinute()) {
        return true;
      }
      return this._second < solar.getSecond();
    }
    isAfter(solar) {
      if (this._year > solar.getYear()) {
        return true;
      }
      if (this._year < solar.getYear()) {
        return false;
      }
      if (this._month > solar.getMonth()) {
        return true;
      }
      if (this._month < solar.getMonth()) {
        return false;
      }
      if (this._day > solar.getDay()) {
        return true;
      }
      if (this._day < solar.getDay()) {
        return false;
      }
      if (this._hour > solar.getHour()) {
        return true;
      }
      if (this._hour < solar.getHour()) {
        return false;
      }
      if (this._minute > solar.getMinute()) {
        return true;
      }
      if (this._minute < solar.getMinute()) {
        return false;
      }
      return this._second > solar.getSecond();
    }
    subtract(solar) {
      return SolarUtil.getDaysBetween(solar.getYear(), solar.getMonth(), solar.getDay(), this._year, this._month, this._day);
    }
    subtractMinute(solar) {
      let days = this.subtract(solar);
      const cm = this._hour * 60 + this._minute;
      const sm = solar.getHour() * 60 + solar.getMinute();
      let m = cm - sm;
      if (m < 0) {
        m += 1440;
        days--;
      }
      m += days * 1440;
      return m;
    }
  };
  var Solar = _Solar;
  Solar.J2000 = 2451545;
  var SolarSeason = class _SolarSeason {
    static fromYm(year, month) {
      return new _SolarSeason(year, month);
    }
    static fromDate(date) {
      return _SolarSeason.fromYm(date.getFullYear(), date.getMonth() + 1);
    }
    constructor(year, month) {
      this._year = year;
      this._month = month;
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    getIndex() {
      return Math.ceil(this._month / 3);
    }
    next(seasons) {
      const month = SolarMonth.fromYm(this._year, this._month).next(3 * seasons);
      return _SolarSeason.fromYm(month.getYear(), month.getMonth());
    }
    getMonths() {
      const l = [];
      const index = this.getIndex() - 1;
      for (let i = 0; i < 3; i++) {
        l.push(SolarMonth.fromYm(this._year, 3 * index + i + 1));
      }
      return l;
    }
    toString() {
      return `${this.getYear()}.${this.getIndex()}`;
    }
    toFullString() {
      return `${this.getYear()}\u5E74${this.getIndex()}\u5B63\u5EA6`;
    }
  };
  var SolarHalfYear = class _SolarHalfYear {
    static fromYm(year, month) {
      return new _SolarHalfYear(year, month);
    }
    static fromDate(date) {
      return _SolarHalfYear.fromYm(date.getFullYear(), date.getMonth() + 1);
    }
    constructor(year, month) {
      this._year = year;
      this._month = month;
    }
    getYear() {
      return this._year;
    }
    getMonth() {
      return this._month;
    }
    getIndex() {
      return Math.ceil(this._month / 6);
    }
    next(halfYears) {
      const month = SolarMonth.fromYm(this._year, this._month).next(6 * halfYears);
      return _SolarHalfYear.fromYm(month.getYear(), month.getMonth());
    }
    getMonths() {
      const l = [];
      const index = this.getIndex() - 1;
      for (let i = 0; i < 6; i++) {
        l.push(SolarMonth.fromYm(this._year, 6 * index + i + 1));
      }
      return l;
    }
    toString() {
      return `${this.getYear()}.${this.getIndex()}`;
    }
    toFullString() {
      const name = ["\u4E0A", "\u4E0B"][this.getIndex() - 1];
      return `${this.getYear()}\u5E74${name}\u534A\u5E74`;
    }
  };
  var SolarYear = class _SolarYear {
    static fromYear(year) {
      return new _SolarYear(year);
    }
    static fromDate(date) {
      return _SolarYear.fromYear(date.getFullYear());
    }
    constructor(year) {
      this._year = year;
    }
    getYear() {
      return this._year;
    }
    next(years) {
      return _SolarYear.fromYear(this._year + years);
    }
    getMonths() {
      const l = [];
      const m = SolarMonth.fromYm(this._year, 1);
      l.push(m);
      for (let i = 1; i < 12; i++) {
        l.push(m.next(i));
      }
      return l;
    }
    toString() {
      return `${this.getYear()}`;
    }
    toFullString() {
      return `${this.getYear()}\u5E74`;
    }
  };
  I18n.init();

  // src/engines/rijia.ts
  var YANG_ORDER3 = [1, 8, 3, 4, 9, 2, 7, 6];
  var DOOR_ORDER2 = ["\u4F11\u95E8", "\u751F\u95E8", "\u4F24\u95E8", "\u675C\u95E8", "\u666F\u95E8", "\u6B7B\u95E8", "\u60CA\u95E8", "\u5F00\u95E8"];
  var GOD_ORDER_YANG = ["\u503C\u7B26", "\u87A3\u86C7", "\u592A\u9634", "\u516D\u5408", "\u767D\u864E", "\u7384\u6B66", "\u4E5D\u5730", "\u4E5D\u5929"];
  var GOD_ORDER_YIN2 = ["\u503C\u7B26", "\u4E5D\u5929", "\u4E5D\u5730", "\u7384\u6B66", "\u767D\u864E", "\u516D\u5408", "\u592A\u9634", "\u87A3\u86C7"];
  var DOOR_HOME_PALACE3 = {
    "\u4F11\u95E8": 1,
    "\u751F\u95E8": 8,
    "\u4F24\u95E8": 3,
    "\u675C\u95E8": 4,
    "\u666F\u95E8": 9,
    "\u6B7B\u95E8": 2,
    "\u60CA\u95E8": 7,
    "\u5F00\u95E8": 6
  };
  var PALACE_ORIGINAL_STAR2 = {
    1: "\u5929\u84EC",
    2: "\u5929\u82AE",
    3: "\u5929\u51B2",
    4: "\u5929\u8F85",
    5: "\u5929\u79BD",
    6: "\u5929\u5FC3",
    7: "\u5929\u67F1",
    8: "\u5929\u4EFB",
    9: "\u5929\u82F1"
  };
  var STAR_ORDER = ["\u5929\u84EC", "\u5929\u4EFB", "\u5929\u51B2", "\u5929\u8F85", "\u5929\u82F1", "\u5929\u82AE", "\u5929\u67F1", "\u5929\u5FC3"];
  var JIAZIANCHOR = new Date(2e3, 0, 7);
  function dayGzIdx(y, m, d) {
    const target = new Date(y, m - 1, d);
    const diff = Math.round((target.getTime() - JIAZIANCHOR.getTime()) / 864e5);
    return (diff % 60 + 60) % 60;
  }
  function getDayGanZhi(y, m, d) {
    const idx = dayGzIdx(y, m, d);
    return {
      stem: STEMS[idx % 10],
      branch: BRANCHES[idx % 12],
      stemIdx: idx % 10,
      branchIdx: idx % 12,
      gzIdx: idx
    };
  }
  function getRiJiaJu(year, month, day) {
    const sol = Solar.fromYmd(year, month, day);
    const lunar = sol.getLunar();
    const jieQiTable = lunar.getJieQiTable();
    let solsticeDate;
    let isAfterDongZhi;
    const currentDate = new Date(year, month - 1, day);
    const candidates = [];
    for (const y of [year - 1, year]) {
      try {
        const testSol = Solar.fromYmd(y, 6, 21);
        const testLunar = testSol.getLunar();
        const table = testLunar.getJieQiTable();
        if (table["\u51AC\u81F3"]) {
          const dz = table["\u51AC\u81F3"];
          candidates.push({
            date: new Date(dz.getYear(), dz.getMonth() - 1, dz.getDay()),
            type: "dong"
          });
        }
        if (table["\u590F\u81F3"]) {
          const xz = table["\u590F\u81F3"];
          candidates.push({
            date: new Date(xz.getYear(), xz.getMonth() - 1, xz.getDay()),
            type: "xia"
          });
        }
      } catch {
      }
    }
    if (jieQiTable["\u51AC\u81F3"]) {
      const dz = jieQiTable["\u51AC\u81F3"];
      candidates.push({
        date: new Date(dz.getYear(), dz.getMonth() - 1, dz.getDay()),
        type: "dong"
      });
    }
    if (jieQiTable["\u590F\u81F3"]) {
      const xz = jieQiTable["\u590F\u81F3"];
      candidates.push({
        date: new Date(xz.getYear(), xz.getMonth() - 1, xz.getDay()),
        type: "xia"
      });
    }
    const validCandidates = candidates.filter((c) => c.date <= currentDate);
    validCandidates.sort((a, b) => b.date.getTime() - a.date.getTime());
    if (validCandidates.length === 0) {
      return { juNumber: 1, dun: "yang", yuan: "\u4E0A" };
    }
    const nearest = validCandidates[0];
    solsticeDate = nearest.date;
    isAfterDongZhi = nearest.type === "dong";
    const totalDays = Math.round(
      (currentDate.getTime() - solsticeDate.getTime()) / 864e5
    );
    const chartGzIdx = dayGzIdx(year, month, day);
    let n = Math.floor(totalDays / 60);
    if (totalDays > 0 && chartGzIdx === 0 && totalDays % 60 !== 0) {
      n += 1;
    }
    const yangSeq = [1, 7, 4];
    const yinSeq = [9, 3, 6];
    const seq = isAfterDongZhi ? yangSeq : yinSeq;
    const juNumber = seq[n % 3];
    const dun = isAfterDongZhi ? "yang" : "yin";
    const yuanNames = ["\u4E0A", "\u4E2D", "\u4E0B"];
    const yuan = yuanNames[n % 3];
    return { juNumber, dun, yuan };
  }
  function riJiaGenerate(year, month, day) {
    const dayGz = getDayGanZhi(year, month, day);
    const dayStem = dayGz.stem;
    const dayBranch = dayGz.branch;
    const { juNumber, dun, yuan } = getRiJiaJu(year, month, day);
    const isYang = dun === "yang";
    const earthPlate = layoutEarthPlate(juNumber, dun);
    const dayXunShou = findXunShou(dayStem, dayBranch);
    const { zhiFuStar, zhiShiDoor } = resolveZhiFuShi(dayStem, dayBranch, earthPlate);
    const stemForFind = dayStem === "\u7532" ? dayXunShou.liuYi : dayStem;
    const stemPalace = findStemOnEarth(earthPlate, stemForFind);
    const stemPalaceEff = stemPalace === 5 ? 2 : stemPalace;
    const skyStars = layoutSkyStars(zhiFuStar, stemForFind, earthPlate);
    const dayFullIdx = (() => {
      const si = STEMS.indexOf(dayStem);
      const bi = BRANCHES.indexOf(dayBranch);
      for (let i = 0; i < 60; i++) {
        if (i % 10 === si && i % 12 === bi) return i;
      }
      return 0;
    })();
    const posInXun = dayFullIdx % 10;
    const doorHomePalace = DOOR_HOME_PALACE3[zhiShiDoor] || 1;
    let doorFinalPalace = doorHomePalace;
    for (let i = 0; i < posInXun; i++) {
      if (isYang) {
        doorFinalPalace = doorFinalPalace % 9 + 1;
      } else {
        doorFinalPalace = (doorFinalPalace - 2 + 9) % 9 + 1;
      }
    }
    const doorFinalEff = doorFinalPalace === 5 ? 2 : doorFinalPalace;
    const doorStartIdx = DOOR_ORDER2.indexOf(zhiShiDoor);
    const doorYangStartIdx = YANG_ORDER3.indexOf(doorFinalEff);
    const doors = /* @__PURE__ */ new Map();
    for (let i = 0; i < 8; i++) {
      const door = DOOR_ORDER2[(doorStartIdx + i) % 8];
      const palace = YANG_ORDER3[(doorYangStartIdx + i) % 8];
      doors.set(palace, door);
    }
    const godSeq = isYang ? GOD_ORDER_YANG : GOD_ORDER_YIN2;
    const godStartIdx = YANG_ORDER3.indexOf(stemPalaceEff);
    const gods = /* @__PURE__ */ new Map();
    for (let i = 0; i < 8; i++) {
      gods.set(YANG_ORDER3[(godStartIdx + i) % 8], godSeq[i]);
    }
    const diGods = layoutDiGods(earthPlate, dayXunShou.liuYi, dun);
    const kongWang = getKongWang(dayStem, dayBranch);
    const dHomeIdx = YANG_ORDER3.indexOf(doorHomePalace === 5 ? 2 : doorHomePalace);
    const dCurrIdx = YANG_ORDER3.indexOf(doorFinalEff);
    const gearSteps = ((dCurrIdx - dHomeIdx) % 8 + 8) % 8;
    const xunStemIdx = STEMS.indexOf(dayXunShou.xunShou[0]);
    const xunBranchIdx = BRANCHES.indexOf(dayXunShou.xunShou[1]);
    const branchOffset = ((xunBranchIdx - xunStemIdx) % 12 + 12) % 12;
    const customHiddenStems = /* @__PURE__ */ new Map();
    const stem5 = earthPlate.get(5);
    if (stem5) {
      const si5 = STEMS.indexOf(stem5);
      const branchIdx5 = (si5 + branchOffset) % 12;
      customHiddenStems.set(5, [stem5 + BRANCHES[branchIdx5]]);
    }
    for (const num of YANG_ORDER3) {
      const palaceRingIdx = YANG_ORDER3.indexOf(num);
      const sourceRingIdx = ((palaceRingIdx - gearSteps) % 8 + 8) % 8;
      const sourcePalace = YANG_ORDER3[sourceRingIdx];
      const hiddenStem = earthPlate.get(sourcePalace) || "";
      const si = STEMS.indexOf(hiddenStem);
      const matchBranchIdx = (si + branchOffset) % 12;
      customHiddenStems.set(num, [hiddenStem + BRANCHES[matchBranchIdx]]);
    }
    const YI_MA_MAP2 = {
      "\u7533": "\u5BC5",
      "\u5B50": "\u5BC5",
      "\u8FB0": "\u5BC5",
      "\u5DF3": "\u4EA5",
      "\u9149": "\u4EA5",
      "\u4E11": "\u4EA5",
      "\u5BC5": "\u7533",
      "\u5348": "\u7533",
      "\u620C": "\u7533",
      "\u4EA5": "\u5DF3",
      "\u536F": "\u5DF3",
      "\u672A": "\u5DF3"
    };
    const yiMaBranch = YI_MA_MAP2[dayBranch];
    const BRANCH_PALACE = {
      "\u5B50": 1,
      "\u4E11": 8,
      "\u5BC5": 8,
      "\u536F": 3,
      "\u8FB0": 4,
      "\u5DF3": 4,
      "\u5348": 9,
      "\u672A": 2,
      "\u7533": 2,
      "\u9149": 7,
      "\u620C": 6,
      "\u4EA5": 6
    };
    const postHorsePalace = yiMaBranch ? BRANCH_PALACE[yiMaBranch] || 0 : 0;
    let jiGongTargetPalace;
    let jiGanStemValue = "";
    if (stem5) {
      jiGanStemValue = stem5;
      for (const [p, star] of skyStars.entries()) {
        if (star === "\u5929\u82AE" && p !== 5) {
          jiGongTargetPalace = p;
          break;
        }
      }
      if (!jiGongTargetPalace) jiGongTargetPalace = 2;
    }
    const tianYiStar = PALACE_ORIGINAL_STAR2[stemPalaceEff] || "\u5929\u84EC";
    let tianYiPalace = stemPalaceEff;
    for (const [p, star] of skyStars.entries()) {
      if (star === tianYiStar) {
        tianYiPalace = p;
        break;
      }
    }
    const palaces = assemblePalaces(
      earthPlate,
      skyStars,
      doors,
      gods,
      kongWang,
      void 0,
      void 0,
      diGods,
      customHiddenStems
    );
    for (const p of palaces) {
      if (p.palaceNumber === postHorsePalace) {
        p.marks.push("\u9A6C");
      }
      if (jiGongTargetPalace && p.palaceNumber === jiGongTargetPalace && p.palaceNumber !== 5) {
        p.jiGanStem = jiGanStemValue;
      }
    }
    const STEM_COLORS2 = {
      "\u7532": "#228B22",
      "\u4E59": "#228B22",
      "\u4E19": "#DC143C",
      "\u4E01": "#DC143C",
      "\u620A": "#DAA520",
      "\u5DF1": "#DAA520",
      "\u5E9A": "#B8860B",
      "\u8F9B": "#B8860B",
      "\u58EC": "#4169E1",
      "\u7678": "#4169E1"
    };
    const sol = Solar.fromYmd(year, month, day);
    const lunar = sol.getLunar();
    const ec = lunar.getEightChar();
    return {
      palaces,
      zhiFuStar,
      zhiShiDoor,
      zhiFuPalace: stemPalaceEff,
      zhiShiPalace: doorFinalEff,
      // 值使门最终落宫 (步进法)
      dun,
      juNumber,
      yuan,
      type: "rijia",
      kongWang,
      tianYiStar,
      tianYiPalace,
      jiGongArrow: jiGongTargetPalace ? {
        palace: jiGongTargetPalace,
        color: STEM_COLORS2[jiGanStemValue] || "#DAA520"
      } : void 0,
      fourPillars: {
        year: { gan: String(ec.getYearGan()), zhi: String(ec.getYearZhi()) },
        month: { gan: String(ec.getMonthGan()), zhi: String(ec.getMonthZhi()) },
        day: { gan: dayStem, zhi: dayBranch },
        hour: { gan: "", zhi: "" }
      }
    };
  }

  // src/engines/maoshan.ts
  var YANG_DUN_TABLE = {
    // [上元, 中元, 下元]
    "\u51AC\u81F3": [1, 7, 4],
    "\u60CA\u86F0": [1, 7, 4],
    "\u5C0F\u5BD2": [2, 8, 5],
    "\u5927\u5BD2": [3, 9, 6],
    "\u6625\u5206": [3, 9, 6],
    "\u7ACB\u6625": [8, 5, 2],
    "\u96E8\u6C34": [9, 6, 3],
    "\u6E05\u660E": [4, 1, 7],
    "\u7ACB\u590F": [4, 1, 7],
    "\u8C37\u96E8": [5, 2, 8],
    "\u5C0F\u6EE1": [5, 2, 8],
    "\u8292\u79CD": [6, 3, 9]
  };
  var YIN_DUN_TABLE = {
    "\u590F\u81F3": [9, 3, 6],
    "\u767D\u9732": [9, 3, 6],
    "\u5C0F\u6691": [8, 2, 5],
    "\u5927\u6691": [7, 1, 4],
    "\u79CB\u5206": [7, 1, 4],
    "\u7ACB\u79CB": [2, 5, 8],
    "\u5904\u6691": [1, 4, 7],
    "\u5BD2\u9732": [6, 9, 3],
    "\u7ACB\u51AC": [6, 9, 3],
    "\u971C\u964D": [5, 8, 2],
    "\u5C0F\u96EA": [5, 8, 2],
    "\u5927\u96EA": [4, 7, 1]
  };
  var YANG_DUN_TERMS = new Set(Object.keys(YANG_DUN_TABLE));
  function isYangDunTerm(solarTerm) {
    return YANG_DUN_TERMS.has(solarTerm);
  }
  function maoShanJu(solarTerm, elapsedHours) {
    const isYangDun = isYangDunTerm(solarTerm);
    const table = isYangDun ? YANG_DUN_TABLE[solarTerm] : YIN_DUN_TABLE[solarTerm];
    if (!table) {
      return { isYangDun: true, juNumber: 1, yuan: "\u4E0A" };
    }
    const elapsedShichen = Math.floor(elapsedHours / 2);
    let yuan;
    let juIdx;
    if (elapsedShichen < 60) {
      yuan = "\u4E0A";
      juIdx = 0;
    } else if (elapsedShichen < 120) {
      yuan = "\u4E2D";
      juIdx = 1;
    } else {
      yuan = "\u4E0B";
      juIdx = 2;
    }
    const juNumber = table[juIdx];
    return { isYangDun, juNumber, yuan };
  }

  // src/engines/zhirun.ts
  var YANG_DUN_TABLE2 = {
    "\u51AC\u81F3": [1, 7, 4],
    "\u60CA\u86F0": [1, 7, 4],
    "\u5C0F\u5BD2": [2, 8, 5],
    "\u5927\u5BD2": [3, 9, 6],
    "\u6625\u5206": [3, 9, 6],
    "\u7ACB\u6625": [8, 5, 2],
    "\u96E8\u6C34": [9, 6, 3],
    "\u6E05\u660E": [4, 1, 7],
    "\u7ACB\u590F": [4, 1, 7],
    "\u8C37\u96E8": [5, 2, 8],
    "\u5C0F\u6EE1": [5, 2, 8],
    "\u8292\u79CD": [6, 3, 9]
  };
  var YIN_DUN_TABLE2 = {
    "\u590F\u81F3": [9, 3, 6],
    "\u767D\u9732": [9, 3, 6],
    "\u5C0F\u6691": [8, 2, 5],
    "\u5927\u6691": [7, 1, 4],
    "\u79CB\u5206": [7, 1, 4],
    "\u7ACB\u79CB": [2, 5, 8],
    "\u5904\u6691": [1, 4, 7],
    "\u5BD2\u9732": [6, 9, 3],
    "\u7ACB\u51AC": [6, 9, 3],
    "\u971C\u964D": [5, 8, 2],
    "\u5C0F\u96EA": [5, 8, 2],
    "\u5927\u96EA": [4, 7, 1]
  };
  function isUpperYuanFuTou(gzIndex2) {
    const s = gzIndex2 % 10;
    const b = gzIndex2 % 12;
    return (s === 0 || s === 5) && (b === 0 || b === 3 || b === 6 || b === 9);
  }
  function findUpperYuanFuTouOffset(gzIndex2) {
    for (let offset = 0; offset <= 60; offset++) {
      const idx = ((gzIndex2 - offset) % 60 + 60) % 60;
      if (isUpperYuanFuTou(idx)) return offset;
    }
    return 0;
  }
  var JIEQI_SEQUENCE = [
    "\u51AC\u81F3",
    "\u5C0F\u5BD2",
    "\u5927\u5BD2",
    "\u7ACB\u6625",
    "\u96E8\u6C34",
    "\u60CA\u86F0",
    "\u6625\u5206",
    "\u6E05\u660E",
    "\u8C37\u96E8",
    "\u7ACB\u590F",
    "\u5C0F\u6EE1",
    "\u8292\u79CD",
    "\u590F\u81F3",
    "\u5C0F\u6691",
    "\u5927\u6691",
    "\u7ACB\u79CB",
    "\u5904\u6691",
    "\u767D\u9732",
    "\u79CB\u5206",
    "\u5BD2\u9732",
    "\u971C\u964D",
    "\u7ACB\u51AC",
    "\u5C0F\u96EA",
    "\u5927\u96EA"
  ];
  function getPrevJieQiName(term) {
    const idx = JIEQI_SEQUENCE.indexOf(term);
    if (idx < 0) return "";
    return JIEQI_SEQUENCE[(idx - 1 + 24) % 24];
  }
  function zhiRunJu(solarTerm, dayGzIndex, daysSinceJieQi, nextSolarTerm, daysToNextJieQi) {
    const jieQiDayGz = ((dayGzIndex - daysSinceJieQi) % 60 + 60) % 60;
    const chaoShenDays = findUpperYuanFuTouOffset(jieQiDayGz);
    const daysSinceFuTou = daysSinceJieQi + chaoShenDays;
    const prevTermName = getPrevJieQiName(solarTerm);
    const isCurrentTermZhiRun = (solarTerm === "\u8292\u79CD" || solarTerm === "\u5927\u96EA") && chaoShenDays > 9;
    const isPrevTermZhiRun = (prevTermName === "\u8292\u79CD" || prevTermName === "\u5927\u96EA") && chaoShenDays > 9;
    const isZhiRunTrigger = isCurrentTermZhiRun || isPrevTermZhiRun;
    const totalCycleDays = isZhiRunTrigger ? 30 : 15;
    let effectiveTerm = solarTerm;
    let effectiveDays = daysSinceFuTou;
    if (isPrevTermZhiRun && !isCurrentTermZhiRun) {
      effectiveTerm = prevTermName;
    } else if (daysSinceFuTou >= totalCycleDays && nextSolarTerm) {
      effectiveTerm = nextSolarTerm;
      effectiveDays = daysSinceFuTou - totalCycleDays;
    }
    const isYangDun = isYangDunTerm(effectiveTerm);
    const table = isYangDun ? YANG_DUN_TABLE2[effectiveTerm] : YIN_DUN_TABLE2[effectiveTerm];
    if (!table) {
      return { isYangDun: true, juNumber: 1, yuan: "\u4E0A", chaoShenDays: 0, isZhiRun: false };
    }
    const dayInCycle = effectiveDays % totalCycleDays;
    const yuanDay = dayInCycle % 15;
    let yuan;
    let juIdx;
    if (yuanDay < 5) {
      yuan = "\u4E0A";
      juIdx = 0;
    } else if (yuanDay < 10) {
      yuan = "\u4E2D";
      juIdx = 1;
    } else {
      yuan = "\u4E0B";
      juIdx = 2;
    }
    const juNumber = table[juIdx];
    return {
      isYangDun,
      juNumber,
      yuan,
      chaoShenDays,
      isZhiRun: isZhiRunTrigger
    };
  }

  // src/engine.ts
  function generateQimenChart(params) {
    switch (params.type) {
      // ─── 完全自建引擎 ──────────
      case "nianjia":
        return nianJiaGenerate(params.year || (/* @__PURE__ */ new Date()).getFullYear());
      case "yuejia":
        return yueJiaGenerate(
          params.year || (/* @__PURE__ */ new Date()).getFullYear(),
          params.month || 1
        );
      case "rijia":
        return riJiaGenerate(
          params.year || (/* @__PURE__ */ new Date()).getFullYear(),
          params.month || (/* @__PURE__ */ new Date()).getMonth() + 1,
          params.day || (/* @__PURE__ */ new Date()).getDate()
        );
      // ─── 时家引擎 ──────
      case "shijia":
        return handleShiJia(params);
      default:
        throw new Error(`\u672A\u77E5\u7684\u6392\u76D8\u7C7B\u578B: ${params.type}`);
    }
  }
  function handleShiJia(params) {
    switch (params.juMethod) {
      case "maoshan": {
        const result = maoShanJu(params.solarTerm || "\u51AC\u81F3", params.elapsedHours || 0);
        if (params.baseChart) {
          return {
            ...params.baseChart,
            juNumber: result.juNumber,
            dun: result.isYangDun ? "yang" : "yin",
            yuan: result.yuan,
            juMethod: "maoshan"
          };
        }
        throw new Error("\u8305\u5C71\u6CD5\u9700\u8981\u63D0\u4F9B\u57FA\u7840\u76D8");
      }
      case "zhirun": {
        const result = zhiRunJu(
          params.solarTerm || "\u51AC\u81F3",
          params.dayGzIndex || 0,
          params.daysSinceJieQi || 0
        );
        if (params.baseChart) {
          return {
            ...params.baseChart,
            juNumber: result.juNumber,
            dun: result.isYangDun ? "yang" : "yin",
            yuan: result.yuan,
            juMethod: "zhirun"
          };
        }
        throw new Error("\u7F6E\u95F0\u6CD5\u9700\u8981\u63D0\u4F9B\u57FA\u7840\u76D8");
      }
      case "chaibu":
      default:
        if (params.baseChart) return { ...params.baseChart, juMethod: "chaibu" };
        throw new Error("\u62C6\u8865\u6CD5\u9700\u8981\u63D0\u4F9B\u57FA\u7840\u76D8");
    }
  }

  // src/data/shi_gan_ke_ying.json
  var shi_gan_ke_ying_default = {
    \u4E59\u52A0\u4E59: { name: "\u65E5\u5947\u4F0F\u541F", type: "\u5E73", desc: "\u4E0D\u5B9C\u8C12\u8D35\u6C42\u540D\uFF0C\u51E1\u4E8B\u5B9C\u5B89\u5206\u5B88\u5DF1\u3001\u5B9C\u5B88\u4E0D\u5B9C\u653B\u3002\u4E8B\u60C5\u505C\u6EDE\u4E0D\u524D\uFF0C\u8FDB\u5C55\u7F13\u6162\u3002" },
    \u4E59\u52A0\u4E19: { name: "\u5947\u4EEA\u987A\u9042", type: "\u5409", desc: "\u5409\u661F\u5219\u8FC1\u5B98\u8FDB\u804C\uFF0C\u51F6\u661F\u5219\u592B\u59BB\u53CD\u76EE\u3002\u6728\u706B\u901A\u660E\uFF0C\u6709\u8D35\u4EBA\u6276\u6301\uFF0C\u5229\u6587\u4E66\u8C12\u8D35\u3002" },
    \u4E59\u52A0\u4E01: { name: "\u5947\u4EEA\u76F8\u4F50", type: "\u5409", desc: "\u6700\u5229\u6587\u4E66\u8003\u8BD5\uFF0C\u767E\u4E8B\u53EF\u505A\u3002\u5B98\u4E8B\u6709\u8D35\u4EBA\u6276\u52A9\u3002\u8FDF\u4E2D\u5F97\u901F\uFF0C\u4E59\u751F\u4E01\u65FA\u3002" },
    \u4E59\u52A0\u620A: { name: "\u5229\u9634\u5BB3\u9633", type: "\u5E73", desc: "\u5229\u9634\u4EBA\uFF08\u5973\u5B50\uFF09\uFF0C\u4E0D\u5229\u9633\u4EBA\uFF08\u7537\u5B50\uFF09\u3002\u95E8\u5409\u5C1A\u53EF\u8C0B\uFF0C\u95E8\u51F6\u6216\u8FEB\u5219\u7834\u8D22\u4F24\u4EBA\u3002" },
    \u4E59\u52A0\u5DF1: { name: "\u65E5\u5947\u5165\u5893", type: "\u51F6", desc: "\u65E5\u5947\u88AB\u571F\u6697\u6627\u3002\u95E8\u51F6\u4E8B\u5FC5\u51F6\uFF0C\u9047\u5F00\u95E8\u5219\u4E3A\u5730\u9041\u53CD\u5409\u3002\u4E0D\u5229\u5973\u6027\u884C\u4E8B\uFF0C\u9002\u5408\u767D\u5929\u884C\u52A8\u3002" },
    \u4E59\u52A0\u5E9A: { name: "\u65E5\u5947\u88AB\u5211", type: "\u51F6", desc: "\u5E9A\u91D1\u514B\u4E59\u6728\uFF0C\u4E89\u8BBC\u7834\u8D22\uFF0C\u592B\u59BB\u5404\u6000\u79C1\u5FC3\u3002\u95E8\u6237\u7834\u8D25\uFF0C\u51FA\u884C\u591A\u7275\u7ECA\u3002" },
    \u4E59\u52A0\u8F9B: { name: "\u9752\u9F99\u9003\u8D70", type: "\u51F6", desc: "\u8F9B\u91D1\u514B\u4E59\u6728\uFF0C\u9F99\u906D\u5211\u5236\u3002\u4E3B\u5974\u4EC6\u76D7\u7A83\u3001\u516D\u755C\u7686\u4F24\u3002\u884C\u4EBA\u8D70\u5931\u4E0D\u56DE\uFF0C\u8D22\u5BCC\u635F\u5931\u3002" },
    \u4E59\u52A0\u58EC: { name: "\u65E5\u5947\u5165\u5730", type: "\u51F6", desc: "\u5C0A\u5351\u6096\u4E71\uFF0C\u5B98\u8BBC\u662F\u975E\u3002\u6709\u4EBA\u6697\u4E2D\u8C0B\u5BB3\uFF0C\u4E8B\u591A\u865A\u5047\u4E0D\u5B9E\u3002\u5185\u5FC3\u77DB\u76FE\u72B9\u8C6B\u3002" },
    \u4E59\u52A0\u7678: { name: "\u534E\u76D6\u9022\u661F", type: "\u5E73", desc: "\u5229\u9041\u8FF9\u4FEE\u9053\u3001\u9690\u533F\u85CF\u5F62\u3001\u8EB2\u707E\u907F\u96BE\u3002\u56F0\u5883\u6697\u85CF\u8F6C\u673A\uFF0C\u5B9C\u4EE5\u9000\u4E3A\u8FDB\u3001\u66F2\u7EBF\u6551\u56FD\u3002" },
    \u4E19\u52A0\u4E59: { name: "\u65E5\u6708\u5E76\u884C", type: "\u5409", desc: "\u4E19\u4E59\u4E24\u5947\u76F8\u4F50\uFF0C\u9634\u9633\u8C03\u548C\u3002\u516C\u79C1\u8C0B\u5212\u5408\u5B9C\u987A\u5229\uFF0C\u7279\u522B\u5229\u4E8E\u5408\u4F5C\u4E8B\u52A1\u3002" },
    \u4E19\u52A0\u4E19: { name: "\u6708\u5947\u6096\u5E08", type: "\u51F6", desc: "\u4E8C\u4E19\u76F8\u6096\uFF0C\u706B\u708E\u592A\u8FC7\u3002\u6587\u4E66\u8D70\u5931\u3001\u4FE1\u606F\u6DF7\u4E71\u3002\u7269\u6781\u5FC5\u53CD\uFF0C\u5FCC\u5F3A\u884C\u7A81\u7834\u5B9C\u5B88\u3002" },
    \u4E19\u52A0\u4E01: { name: "\u661F\u5947\u6731\u96C0", type: "\u5E73", desc: "\u4E19\u4E01\u540C\u706B\u3002\u8D35\u4EBA\u6587\u4E66\u5409\u5229\uFF0C\u5F97\u751F\u95E8\u4E3A\u5929\u9041\u3002\u6D4B\u75C5\u4E0D\u5409\uFF0C\u4E3B\u708E\u75C7\u3001\u773C\u75BE\u5FC3\u75BE\u3002" },
    \u4E19\u52A0\u620A: { name: "\u98DE\u9E1F\u8DCC\u7A74", type: "\u5927\u5409", desc: "\u5947\u95E8\u7B2C\u4E00\u5409\u683C\uFF01\u4E19\u706B\u56DE\u7532\u6BCD\u8EAB\u8FB9\u5982\u9E1F\u5F52\u5DE2\u3002\u767E\u4E8B\u5409\u7965\u5982\u610F\uFF0C\u5FC3\u60F3\u4E8B\u6210\uFF0C\u53EF\u4E0D\u52B3\u800C\u83B7\u3002" },
    \u4E19\u52A0\u5DF1: { name: "\u706B\u6096\u5165\u5211", type: "\u51F6", desc: "\u4E19\u706B\u5165\u620C\u5893\uFF0C\u56DA\u4EBA\u5211\u6756\u3001\u6587\u4E66\u4E0D\u884C\u3002\u8868\u91CC\u4E0D\u4E00\uFF0C\u5C0F\u4EBA\u884C\u5F84\u3002\u51E1\u4E8B\u5931\u610F\u4E14\u8FDF\u3002" },
    \u4E19\u52A0\u5E9A: { name: "\u8367\u5165\u592A\u767D", type: "\u5927\u51F6", desc: "\u4E19\u5E9A\u76F8\u51B2\u706B\u91D1\u4EA4\u6218\u3002\u95E8\u6237\u7834\u8D25\u3001\u76D7\u8D3C\u8017\u5931\u3002\u52A8\u683C\uFF1A\u6D4B\u4E8B\u7686\u52A8\uFF0C\u6C42\u8D22\u591A\u7834\u3002" },
    \u4E19\u52A0\u8F9B: { name: "\u65E5\u6708\u76F8\u4F1A", type: "\u5409", desc: "\u4E19\u8F9B\u76F8\u5408\uFF0C\u8C0B\u4E8B\u80FD\u6210\uFF0C\u75C5\u4EBA\u65E0\u51F6\u3002\u5229\u4E8E\u5408\u4F5C\u7B49\u5F85\uFF0C\u4F46\u5408\u4F5C\u4E2D\u987B\u9632\u9690\u60A3\uFF0C\u53CA\u65F6\u6C9F\u901A\u3002" },
    \u4E19\u52A0\u58EC: { name: "\u706B\u5165\u5929\u7F57", type: "\u51F6", desc: "\u58EC\u4E3A\u5929\u7F57\uFF0C\u4E19\u706B\u51B2\u514B\u3002\u4E3A\u5BA2\u4E0D\u5229\uFF0C\u662F\u975E\u9887\u591A\u3002\u9EBB\u70E6\u591A\u4E3A\u5916\u90E8\u539F\u56E0\uFF0C\u8D8A\u8FDB\u5C55\u4E71\u5B50\u8D8A\u591A\u3002" },
    \u4E19\u52A0\u7678: { name: "\u534E\u76D6\u6096\u5E08", type: "\u51F6", desc: "\u7678\u6C34\u514B\u4E19\u706B\uFF0C\u9634\u4EBA\u4F5C\u795F\u3001\u707E\u7978\u9891\u751F\u3002\u8D35\u8D31\u7686\u4E0D\u5229\uFF0C\u987B\u4ECE\u5185\u90E8\u627E\u539F\u56E0\u3001\u68C0\u67E5\u8EAB\u8FB9\u4EBA\u3002" },
    \u4E01\u52A0\u4E59: { name: "\u4EBA\u9041\u5409\u683C", type: "\u5409", desc: "\u53C8\u540D\u7389\u5973\u5947\u751F\u683C\u3002\u8D35\u4EBA\u52A0\u5B98\u8FDB\u7235\uFF0C\u5E38\u4EBA\u5229\u5A5A\u59FB\u8D22\u559C\u3002\u5229\u6587\u4E66\u5408\u540C\uFF0C\u9022\u592A\u9634\u751F\u95E8\u4E3A\u4EBA\u9041\u3002" },
    \u4E01\u52A0\u4E19: { name: "\u661F\u968F\u6708\u8F6C", type: "\u5409", desc: "\u8D35\u4EBA\u8D8A\u7EA7\u9AD8\u5347\uFF0C\u5E38\u4EBA\u9700\u5FCD\u8010\u4EE5\u514D\u4E50\u6781\u751F\u60B2\u3002\u5229\u4E8E\u8DDF\u968F\u8D35\u4EBA\u529E\u4E8B\uFF0C\u4E3B\u5BA2\u7686\u5229\u3002" },
    \u4E01\u52A0\u4E01: { name: "\u5947\u5165\u592A\u9634", type: "\u5409", desc: "\u6587\u4E66\u8BC1\u4EF6\u5373\u81F3\uFF0C\u559C\u4E8B\u9042\u5FC3\uFF0C\u4E07\u4E8B\u5982\u610F\u3002\u8BF8\u4E8B\u53EF\u8C0B\uFF0C\u4F46\u60DF\u6050\u76F8\u4E89\u3002\u7528\u5175\u5B9C\u5148\u4E3E\u3001\u5229\u4E3A\u5BA2\u3002" },
    \u4E01\u52A0\u620A: { name: "\u9752\u9F99\u8000\u660E", type: "\u5409", desc: "\u4E01\u706B\u751F\u620A\u571F\u3002\u5B98\u4EBA\u4E3B\u5347\u8FC1\uFF0C\u5E38\u4EBA\u4E3B\u5A01\u660C\u3002\u9022\u8D35\u4EBA\u52A9\uFF0C\u6C42\u5B98\u8C0B\u804C\u7686\u9042\u3002" },
    \u4E01\u52A0\u5DF1: { name: "\u706B\u5165\u52FE\u9648", type: "\u51F6", desc: "\u53C8\u540D\u7389\u5973\u65BD\u6069\u683C\u3002\u5978\u79C1\u4EC7\u51A4\uFF0C\u4E8B\u56E0\u5973\u4EBA\u3002\u5E0C\u671B\u9677\u5165\u9677\u9631\uFF0C\u80CC\u540E\u6709\u5C0F\u4EBA\u4F5C\u795F\u3002" },
    \u4E01\u52A0\u5E9A: { name: "\u7389\u5973\u5211\u6740", type: "\u51F6", desc: "\u6587\u4E66\u963B\u9694\uFF0C\u51E1\u4E8B\u96BE\u4EE5\u5F3A\u56FE\uFF0C\u53CD\u590D\u4E0D\u5E38\u3002\u6D4B\u4E8B\u505C\u6EDE\u4E0D\u524D\uFF0C\u5E9A\u4E34\u65FA\u5219\u5FC5\u4E3B\u5927\u6218\u3002" },
    \u4E01\u52A0\u8F9B: { name: "\u6731\u96C0\u5165\u72F1", type: "\u51F6", desc: "\u53C8\u540D\u7389\u5973\u4F0F\u864E\u3002\u51E1\u4E8B\u8270\u96BE\u6C42\u8C0B\u4E0D\u6613\u3002\u7F6A\u4EBA\u91CA\u56DA\u8F6C\u673A\uFF0C\u5B98\u4EBA\u53CD\u5931\u4F4D\u3002" },
    \u4E01\u52A0\u58EC: { name: "\u5947\u4EEA\u76F8\u5408", type: "\u5409", desc: "\u4E01\u58EC\u5408\u5316\u6728\u3002\u8D35\u4EBA\u6069\u8BCF\uFF0C\u8BBC\u72F1\u516C\u5E73\u3002\u767E\u4E8B\u6709\u6210\uFF0C\u4F46\u591A\u6D89\u79C1\u60C5\u82DF\u5408\u3002\u5229\u5408\u4F5C\uFF0C\u4E0D\u5229\u51FA\u884C\u3002" },
    \u4E01\u52A0\u7678: { name: "\u6731\u96C0\u6295\u6C5F", type: "\u5927\u51F6", desc: "\u6587\u4E66\u53E3\u820C\u662F\u975E\uFF0C\u7ECF\u5B98\u52A8\u5E9C\u3002\u6731\u96C0\u9047\u7678\u6C34\u51B2\u514B\uFF0C\u6D88\u606F\u5982\u6C89\u6C5F\u4E2D\uFF0C\u97F3\u4FE1\u4E0D\u5230\u3002" },
    \u620A\u52A0\u4E59: { name: "\u9752\u9F99\u5408\u4F1A", type: "\u5409", desc: "\u5409\u4E8B\u66F4\u5409\uFF0C\u51F6\u4E8B\u66F4\u51F6\u3002\u8BF8\u4E8B\u5927\u5409\uFF0C\u6709\u5408\u4F19\u8D35\u4EBA\u76F8\u52A9\u3002\u95E8\u5409\u5219\u5409\uFF0C\u95E8\u51F6\u5219\u51F6\u3002" },
    \u620A\u52A0\u4E19: { name: "\u9752\u9F99\u8F6C\u5149", type: "\u5409", desc: "\u4E19\u706B\u751F\u620A\u571F\u3002\u5F97\u8D35\u4EBA\u751F\u6276\u7167\u5E94\uFF0C\u767E\u4E8B\u9042\u610F\u3002\u6700\u5229\u4E8B\u4E1A\u8D22\u8FD0\uFF0C\u5982\u9752\u9F99\u5F97\u5149\u8F6C\u8FD0\u3002" },
    \u620A\u52A0\u4E01: { name: "\u9752\u9F99\u8000\u660E", type: "\u5409", desc: "\u4E01\u706B\u751F\u620A\u571F\u3002\u8FDB\u8D22\u559C\u5E86\uFF0C\u6587\u4E66\u6709\u5229\u3002\u4E8B\u4E1A\u524D\u666F\u5149\u660E\uFF0C\u5229\u6587\u4E66\u6C42\u540D\u3002" },
    \u620A\u52A0\u620A: { name: "\u9752\u9F99\u4F0F\u541F", type: "\u5E73", desc: "\u51E1\u4E8B\u4E0D\u5229\uFF0C\u9053\u8DEF\u95ED\u585E\u3001\u51FA\u884C\u4E0D\u5229\u3002\u5B9C\u9759\u5B88\u4E3A\u5409\uFF0C\u9700\u6295\u5165\u6BD4\u9884\u671F\u66F4\u591A\u3002" },
    \u620A\u52A0\u5DF1: { name: "\u8D35\u4EBA\u5165\u72F1", type: "\u51F6", desc: "\u516C\u79C1\u7686\u4E0D\u5229\uFF0C\u51E1\u4E8B\u95ED\u585E\u4E0D\u901A\u3002\u620A\uFF08\u94B1\u8D22\u8D35\u4EBA\uFF09\u9677\u5165\u5DF1\uFF08\u9677\u9631\uFF09\uFF0C\u7834\u8D22\u5B98\u707E\u3002" },
    \u620A\u52A0\u5E9A: { name: "\u503C\u7B26\u98DE\u5BAB", type: "\u51F6", desc: "\u5409\u4E8B\u4E0D\u5409\uFF0C\u51F6\u4E8B\u66F4\u51F6\u3002\u503C\u7B26\u7532\u9047\u5E9A\u514B\u6740\u987B\u8EB2\u907F\uFF0C\u4E3B\u8F6C\u79FB\u3001\u9003\u8DD1\u3001\u6362\u5DE5\u4F5C\u3001\u8D44\u91D1\u632A\u7528\u3002" },
    \u620A\u52A0\u8F9B: { name: "\u9752\u9F99\u6298\u8DB3", type: "\u51F6", desc: "\u8F9B\u91D1\u6CC4\u620A\u571F\u3002\u5409\u4E8B\u6210\u51F6\uFF0C\u52A8\u5FC5\u53D7\u4F24\u3002\u4E3B\u8DB3\u75BE\u9AA8\u6298\u4E4B\u707E\u3002" },
    \u620A\u52A0\u58EC: { name: "\u9752\u9F99\u7834\u72F1", type: "\u51F6", desc: "\u620A\u571F\u514B\u58EC\u6C34\u3002\u4E89\u8BBC\u4E0D\u4F11\uFF0C\u4E3B\u5173\u62BC\u62D8\u7981\uFF0C\u6709\u7262\u72F1\u4E4B\u707E\u3002" },
    \u620A\u52A0\u7678: { name: "\u9752\u9F99\u534E\u76D6", type: "\u5E73", desc: "\u620A\u571F\u514B\u7678\u6C34\uFF0C\u5408\u683C\u3002\u9022\u5409\u95E8\u62DB\u798F\u4E34\u95E8\uFF0C\u9022\u51F6\u95E8\u4E8B\u591A\u4E0D\u6210\u3002\u5229\u9690\u533F\u4FEE\u884C\u3002" },
    \u5DF1\u52A0\u4E59: { name: "\u5893\u795E\u4E0D\u660E", type: "\u5E73", desc: "\u51E1\u4E8B\u6697\u6627\u96BE\u56FE\uFF0C\u6709\u8499\u853D\u4FB5\u72AF\u4E4B\u610F\u3002\u5B9C\u9041\u8FF9\u9690\u5F62\uFF0C\u672A\u89C1\u5149\u660E\uFF0C\u5B9C\u9000\u4E0D\u5B9C\u8FDB\u3002" },
    \u5DF1\u52A0\u4E19: { name: "\u706B\u6096\u5730\u6237", type: "\u5E73", desc: "\u706B\u708E\u571F\u71E5\uFF0C\u4E3B\u963B\u788D\u7EA0\u7F20\u3002\u7537\u5B50\u9047\u5C0F\u4EBA\u76F8\u5BB3\uFF0C\u5973\u5B50\u6613\u6709\u611F\u60C5\u662F\u975E\u3002\u5148\u6697\u540E\u660E\u3002" },
    \u5DF1\u52A0\u4E01: { name: "\u6731\u96C0\u5165\u5893", type: "\u51F6", desc: "\u4E01\u706B\u751F\u5DF1\u571F\u98DF\u795E\u6CC4\u6C14\u3002\u6587\u4E66\u4FE1\u606F\u4E0D\u660E\uFF0C\u6697\u6627\u4E4B\u4E8B\u3002\u5978\u79C1\u4EC7\u51A4\u4E8B\u56E0\u5973\u4EBA\u3002" },
    \u5DF1\u52A0\u620A: { name: "\u72AC\u9047\u9752\u9F99", type: "\u5409", desc: "\u95E8\u5409\u8C0B\u671B\u9042\u610F\u3001\u4E0A\u4EBA\u89C1\u559C\uFF0C\u6709\u8D35\u4EBA\u51FA\u94B1\u51FA\u529B\u3002\u95E8\u51F6\u5219\u6789\u52B3\u5FC3\u673A\u3001\u5F92\u52B3\u65E0\u529F\u3002" },
    \u5DF1\u52A0\u5DF1: { name: "\u5730\u6237\u9022\u9B3C", type: "\u51F6", desc: "\u9634\u6697\u56FA\u5B88\uFF0C\u884C\u4EBA\u4E0D\u5F52\u3002\u4E3B\u75BE\u75C5\u7F20\u8EAB\uFF0C\u51E1\u4E8B\u4E0D\u5229\u3002" },
    \u5DF1\u52A0\u5E9A: { name: "\u5211\u683C\u8FD4\u540D", type: "\u5927\u51F6", desc: "\u5E9A\u91D1\u6CC4\u5DF1\u571F\u5165\u5211\u683C\u3002\u51E1\u4E8B\u4E0D\u5229\uFF0C\u4E3B\u5B98\u707E\u5211\u7F5A\u3002\u5229\u4E8E\u6355\u6349\u9003\u72AF\u3002" },
    \u5DF1\u52A0\u8F9B: { name: "\u6E38\u9B42\u5165\u5893", type: "\u51F6", desc: "\u795E\u5FD7\u4E0D\u6E05\uFF0C\u6613\u906D\u5751\u8499\u62D0\u9A97\u3001\u90AA\u795F\u5165\u4FB5\u3002\u5BB9\u6613\u53D7\u9A97\u4E0D\u77E5\u5C0F\u4EBA\u662F\u8C01\u3002\u6D4B\u5B85\u6709\u602A\u5F02\u4E4B\u7269\u3002" },
    \u5DF1\u52A0\u58EC: { name: "\u5730\u7F51\u9AD8\u5F20", type: "\u51F6", desc: "\u5DF1\u571F\u514B\u58EC\u6C34\uFF0C\u5730\u7F51\u9AD8\u5F20\u3002\u4E89\u8BBC\u4E0D\u5DF2\u3001\u884C\u4EBA\u5931\u8E2A\u3002\u4E3B\u7262\u72F1\u62D8\u7981\u3002" },
    \u5DF1\u52A0\u7678: { name: "\u5730\u5211\u7384\u6B66", type: "\u51F6", desc: "\u5DF1\u571F\u514B\u7678\u6C34\u3002\u4E3B\u5978\u76D7\u6697\u6627\u4E4B\u4E8B\u3001\u9634\u8C0B\u8D25\u9732\u3002\u7537\u5973\u75BE\u75C5\u5782\u5371\uFF0C\u6709\u56DA\u72F1\u8BCD\u8BBC\u4E4B\u707E\u3002" },
    \u5E9A\u52A0\u4E59: { name: "\u592A\u767D\u9022\u661F", type: "\u51F6", desc: "\u5E9A\u91D1\u514B\u4E59\u6728\u3002\u9000\u5409\u8FDB\u51F6\uFF0C\u8C0B\u4E3A\u4E0D\u5229\u3002\u5E9A\u4E59\u5408\u5316\u91D1\uFF0C\u5728\u4E7E\u5151\u4E8C\u5BAB\u53CD\u5409\u3002" },
    \u5E9A\u52A0\u4E19: { name: "\u592A\u767D\u5165\u8367", type: "\u5927\u51F6", desc: "\u4E19\u706B\u514B\u5E9A\u91D1\u4EA4\u6218\u3002\u5360\u8D3C\u5FC5\u6765\uFF0C\u4E3A\u5BA2\u8FDB\u5229\u4E3A\u4E3B\u7834\u8D22\u3002\u767D\u864E\u7316\u72C2\u3002" },
    \u5E9A\u52A0\u4E01: { name: "\u592A\u767D\u53D7\u5211", type: "\u51F6", desc: "\u4E01\u706B\u514B\u5E9A\u91D1\u3002\u51E1\u4E8B\u4E0D\u5229\u6709\u66F4\u6539\u4E4B\u8C61\uFF0C\u56E0\u79C1\u533F\u8D77\u5B98\u53F8\u3002\u95EE\u5A5A\u59FB\u6613\u6709\u7B2C\u4E09\u8005\u4ECB\u5165\u3002" },
    \u5E9A\u52A0\u620A: { name: "\u5929\u4E59\u4F0F\u5BAB", type: "\u5E73", desc: "\u767E\u4E8B\u4E0D\u53EF\u8C0B\u4E3A\u51F6\u3002\u4E0D\u5229\u5408\u4F5C\u6613\u6709\u5C0F\u4EBA\uFF0C\u5FCC\u5750\u5730\u6C42\u8D22\u3002\u5148\u7834\u540E\u6210\u3002" },
    \u5E9A\u52A0\u5DF1: { name: "\u592A\u767D\u5927\u5211", type: "\u51F6", desc: "\u5B98\u53F8\u53E3\u820C\uFF0C\u6613\u56E0\u8BC9\u8BBC\u88AB\u5224\u5211\u5165\u72F1\u3002\u5E9A\u4EE3\u8868\u963B\u788D\u5B98\u53F8\uFF0C\u5DF1\u8C61\u5F81\u79C1\u6B32\u9677\u9631\uFF0C\u8FDB\u9000\u4E24\u96BE\u3002" },
    \u5E9A\u52A0\u5E9A: { name: "\u592A\u767D\u540C\u5BAB", type: "\u51F6", desc: "\u53C8\u540D\u6218\u683C\u3002\u4E8C\u5E9A\u592A\u767D\u5E76\u4E34\u3002\u51E1\u4E8B\u96BE\u9042\u4E89\u6597\u4E0D\u4F11\uFF0C\u5B98\u707E\u6A2A\u7978\u3002\u5229\u5BA2\u4E0D\u5229\u4E3B\uFF0C\u5229\u653B\u4E0D\u5229\u5B88\u3002" },
    \u5E9A\u52A0\u8F9B: { name: "\u592A\u767D\u91CD\u950B", type: "\u51F6", desc: "\u5E9A\u8F9B\u540C\u91D1\u5E76\u7ACB\u3002\u8FDC\u884C\u5FC5\u51F6\u3001\u8F66\u6298\u9A6C\u6B7B\u3001\u6C42\u8D22\u5927\u51F6\u3002\u4E3B\u6253\u67B6\u53D7\u4F24\u3001\u56E0\u4E89\u6597\u72AF\u9519\u3002" },
    \u5E9A\u52A0\u58EC: { name: "\u592A\u767D\u9000\u4F4D", type: "\u51F6", desc: "\u58EC\u6C34\u6CC4\u5E9A\u91D1\u3002\u8FDC\u884C\u8FF7\u5931\u9053\u8DEF\uFF0C\u7537\u5973\u97F3\u4FE1\u96BE\u901A\u3002\u79FB\u8361\u683C\uFF1A\u8C0B\u4E8B\u8FC2\u56DE\u66F2\u6298\uFF0C\u4E3B\u6362\u5730\u65B9\u3002" },
    \u5E9A\u52A0\u7678: { name: "\u592A\u767D\u51B2\u5211", type: "\u51F6", desc: "\u53C8\u540D\u5927\u683C\uFF08\u7532\u7533\u5E9A\u4E0E\u7532\u5BC5\u7678\u5BC5\u7533\u51B2\uFF09\u3002\u5927\u4E8B\u4E0D\u5B9C\u5C0F\u4E8B\u6709\u963B\u3002\u51E1\u8C0B\u7686\u65E0\u6210\uFF0C\u4EE5\u66B4\u5236\u66B4\u81EA\u98DF\u6076\u679C\u3002" },
    \u8F9B\u52A0\u4E59: { name: "\u767D\u864E\u7316\u72C2", type: "\u51F6", desc: "\u8F9B\u91D1\u514B\u4E59\u6728\u3002\u5BB6\u8D25\u4EBA\u4EA1\u3001\u8FDC\u884C\u591A\u6B83\u3001\u76D7\u8D3C\u6A2A\u884C\u3002\u767E\u4E8B\u7686\u51F6\u3002" },
    \u8F9B\u52A0\u4E19: { name: "\u5E72\u5408\u6096\u5E08", type: "\u51F6", desc: "\u4E19\u8F9B\u5408\u4F46\u706B\u70BC\u771F\u91D1\u3002\u95E8\u5409\u4E8B\u5409\u95E8\u51F6\u4E8B\u51F6\uFF0C\u6613\u56E0\u8D22\u7269\u81F4\u8BBC\u3002\u5F97\u4EE4\u5219\u53D8\u9769\u7A81\u7834\uFF0C\u5931\u4EE4\u5219\u51B2\u7A81\u3002" },
    \u8F9B\u52A0\u4E01: { name: "\u72F1\u795E\u5F97\u5947", type: "\u5409", desc: "\u8F9B\u4E3A\u72F1\u795E\u4E01\u4E3A\u661F\u5947\u3002\u7ECF\u5546\u83B7\u5229\u500D\u589E\uFF0C\u56DA\u4EBA\u9022\u5929\u8D66\u83B7\u91CA\u3002\u7F6A\u4EBA\u91CA\u653E\u3001\u5B98\u4EBA\u8F6C\u673A\u3002" },
    \u8F9B\u52A0\u620A: { name: "\u56F0\u9F99\u88AB\u4F24", type: "\u5E73", desc: "\u5B98\u53F8\u7834\u8D22\uFF0C\u5C48\u6291\u5B88\u5206\u3002\u8868\u9762\u620A\u751F\u8F9B\u4F3C\u5409\uFF0C\u5B9E\u5219\u5B50\u5348\u76F8\u51B2\u3002\u5984\u52A8\u7978\u6B83\uFF0C\u4E0D\u5B9C\u8F7B\u4E3E\u3002" },
    \u8F9B\u52A0\u5DF1: { name: "\u5165\u72F1\u81EA\u5211", type: "\u51F6", desc: "\u5974\u4EC6\u80CC\u4E3B\uFF0C\u72F1\u8BBC\u96BE\u4F38\u3002\u72AF\u9519\u4E4B\u4EBA\u6389\u5165\u9884\u8BBE\u9677\u9631\uFF0C\u7262\u72F1\u4E4B\u707E\u6E90\u4E8E\u81EA\u8EAB\u79C1\u6B32\u8D2A\u5FF5\u3002" },
    \u8F9B\u52A0\u5E9A: { name: "\u767D\u864E\u51FA\u529B", type: "\u51F6", desc: "\u5E9A\u8F9B\u540C\u91D1\u6BD4\u52AB\u4E89\u950B\u3002\u5200\u5175\u76F8\u63A5\u3001\u4E3B\u5BA2\u76F8\u6B8B\u3002\u7ADE\u4E89\u96BE\u548C\uFF0C\u9000\u8BA9\u53CD\u590D\u3002" },
    \u8F9B\u52A0\u8F9B: { name: "\u4F0F\u541F\u5929\u5EAD", type: "\u51F6", desc: "\u8F9B\u91D1\u81EA\u4E34\u4F0F\u541F\u3002\u516C\u6587\u91CD\u53E0\uFF0C\u4E3B\u5211\u72F1\u4E4B\u4E8B\uFF0C\u51E1\u4E8B\u4E0D\u5229\u3002" },
    \u8F9B\u52A0\u58EC: { name: "\u51F6\u86C7\u5165\u72F1", type: "\u51F6", desc: "\u58EC\u6C34\u6CC4\u8F9B\u91D1\u3002\u4E3B\u6355\u76D7\u65E0\u529F\uFF0C\u6697\u6627\u4E4B\u4E8B\u96BE\u8131\u3002\u5978\u8C0B\u8D25\u9732\u3002" },
    \u8F9B\u52A0\u7678: { name: "\u5929\u7262\u534E\u76D6", type: "\u51F6", desc: "\u7678\u6C34\u6CC4\u8F9B\u91D1\u3002\u9634\u8C0B\u8D25\u9732\uFF0C\u6697\u4E8B\u4E0D\u6210\u3002\u4E3B\u75C5\u60C5\u52A0\u91CD\u3002" },
    \u58EC\u52A0\u4E59: { name: "\u5C0F\u86C7\u5F97\u52BF", type: "\u5409", desc: "\u58EC\u6C34\u751F\u4E59\u6728\uFF0C\u521A\u67D4\u76F8\u6D4E\u3002\u5973\u6027\u67D4\u987A\u7537\u6027\u901A\u8FBE\u3001\u5DE6\u53F3\u9022\u6E90\u3002\u7984\u9A6C\u5149\u534E\uFF0C\u52A8\u6001\u5E73\u8861\u3002" },
    \u58EC\u52A0\u4E19: { name: "\u6C34\u86C7\u5165\u706B", type: "\u51F6", desc: "\u58EC\u6C34\u514B\u4E19\u706B\u3002\u4E3B\u5B98\u707E\u8BBC\u4E8B\uFF0C\u5BA2\u80DC\u4E3B\u8D25\u3002\u6709\u6C34\u706B\u4E4B\u707E\u3002" },
    \u58EC\u52A0\u4E01: { name: "\u5E72\u5408\u86C7\u5211", type: "\u51F6", desc: "\u4E01\u58EC\u5408\u5316\u6728\u4F46\u86C7\u5211\u7F20\u7ED5\u3002\u6587\u4E66\u7275\u8FDE\u4E8B\u52A1\u62D6\u5EF6\u53CD\u590D\u3002\u8D35\u4EBA\u5306\u5306\u52A9\u529B\u77ED\u6682\uFF0C\u7537\u5409\u5973\u51F6\u3002" },
    \u58EC\u52A0\u620A: { name: "\u5C0F\u86C7\u5316\u9F99", type: "\u5409", desc: "\u58EC\u4E3A\u5C0F\u86C7\u620A\u4E3A\u9752\u9F99\u3002\u5351\u5FAE\u8005\u5D1B\u8D77\u3001\u56F0\u987F\u8005\u7A81\u56F4\u3002\u7537\u4EBA\u4E8B\u4E1A\u53D1\u8FBE\uFF0C\u5973\u4EBA\u751F\u4EA7\u987A\u5229\u3002" },
    \u58EC\u52A0\u5DF1: { name: "\u51F6\u86C7\u5165\u72F1", type: "\u51F6", desc: "\u5927\u7978\u5C06\u6210\uFF0C\u592B\u59BB\u4E0D\u7766\u3002\u96BE\u4EE5\u8131\u8EAB\uFF0C\u9634\u8C0B\u7EA0\u7F20\u3002\u8BCD\u8BBC\u7406\u4E8F\uFF0C\u4E0D\u5B9C\u5984\u52A8\u3002" },
    \u58EC\u52A0\u5E9A: { name: "\u592A\u767D\u64D2\u86C7", type: "\u5409", desc: "\u5E9A\u4E3A\u592A\u767D\u58EC\u4E3A\u86C7\u3002\u5211\u72F1\u516C\u5E73\u80FD\u8FA8\u90AA\u6B63\uFF0C\u5B98\u53F8\u4E89\u8BBC\u5224\u51B3\u516C\u5E73\u3002\u51E1\u4E8B\u867D\u96BE\u8FDB\u4F46\u7EC8\u5F97\u516C\u6B63\u3002" },
    \u58EC\u52A0\u8F9B: { name: "\u87A3\u86C7\u76F8\u7F20", type: "\u51F6", desc: "\u7EB5\u5F97\u5409\u95E8\u96BE\u5B89\u5B81\uFF0C\u6709\u8C0B\u5212\u6613\u88AB\u4EBA\u6B3A\u7792\u3002\u7EA0\u7F20\u6B3A\u9A97\u662F\u975E\uFF0C\u56F0\u5883\u4E2D\u53C8\u6DFB\u65B0\u4E71\u3002" },
    \u58EC\u52A0\u58EC: { name: "\u86C7\u5165\u5730\u7F57", type: "\u51F6", desc: "\u53C8\u540D\u5929\u72F1\u81EA\u5211\u3002\u5916\u4E8B\u7F20\u7ED5\u5185\u52A1\u7E41\u6742\uFF0C\u51E1\u4E8B\u8C0B\u6C42\u96BE\u6210\u3002\u7978\u60A3\u591A\u8D77\u4E8E\u5185\u90E8\u3002" },
    \u58EC\u52A0\u7678: { name: "\u590D\u89C1\u87A3\u86C7", type: "\u51F6", desc: "\u5AC1\u5A36\u91CD\u5A5A\uFF0C\u4E8B\u7269\u6CE2\u6298\u53CD\u590D\u3002\u53EF\u80FD\u66F4\u6362\u5408\u4F5C\u65B9\u6216\u4E3B\u4EBA\u3002\u91CD\u590D\u72AF\u9519\u5C61\u6559\u4E0D\u6539\u3002" },
    \u7678\u52A0\u4E59: { name: "\u534E\u76D6\u9022\u661F", type: "\u5E73", desc: "\u8D35\u4EBA\u6709\u7984\u4F4D\u4E4B\u559C\uFF0C\u5E38\u4EBA\u4E3B\u5E73\u5B89\u3002\u6697\u4E2D\u6709\u8D35\u4EBA\u76F8\u52A9\uFF0C\u56F0\u5883\u51FA\u73B0\u8F6C\u673A\u3002\u5B9C\u542B\u84C4\u4E0D\u9732\u950B\u8292\u3002" },
    \u7678\u52A0\u4E19: { name: "\u534E\u76D6\u6096\u5E08", type: "\u51F6", desc: "\u8D35\u8D31\u9022\u4E4B\u7686\u4E0D\u5229\u3002\u5BB9\u6613\u62DB\u60F9\u5C0F\u4EBA\uFF0C\u5E94\u907F\u514D\u5973\u6027\u53C2\u4E0E\u3002\u4E00\u6709\u884C\u52A8\u5C31\u5BB9\u6613\u751F\u4E71\u3002" },
    \u7678\u52A0\u4E01: { name: "\u87A3\u86C7\u592D\u77EB", type: "\u51F6", desc: "\u6587\u4E66\u5B98\u53F8\u7F20\u8EAB\uFF0C\u5982\u706B\u70E7\u85E4\u86C7\u3002\u865A\u60CA\u4E0D\u5B81\u96BE\u4EE5\u6446\u8131\u3002\u5408\u4F5C\u6613\u6563\u4F19\uFF0C\u591A\u53E3\u820C\u4E89\u6597\u3002" },
    \u7678\u52A0\u620A: { name: "\u5929\u4E59\u4F1A\u5408", type: "\u5E73", desc: "\u9022\u5409\u95E8\u5229\u6C42\u8D22\u3001\u5A5A\u59FB\u7F8E\u6EE1\u3001\u8D35\u4EBA\u4FC3\u6210\u3002\u9022\u51F6\u95E8\u6216\u514B\u5236\u5219\u53CD\u62DB\u7978\u60A3\u5B98\u53F8\u662F\u975E\u3002" },
    \u7678\u52A0\u5DF1: { name: "\u534E\u76D6\u5730\u6237", type: "\u5E73", desc: "\u5DF1\u571F\u514B\u7678\u6C34\u3002\u5229\u4FEE\u884C\u9690\u533F\u3001\u6697\u5730\u8C0B\u5212\u3002\u4E0D\u5229\u660E\u9762\u4E4B\u4E8B\u3002" },
    \u7678\u52A0\u5E9A: { name: "\u592A\u767D\u5165\u7F51", type: "\u5927\u51F6", desc: "\u56E0\u66B4\u529B\u4E89\u8BBC\u81EA\u9677\u7F6A\u8D23\u3002\u51E1\u4E8B\u96BE\u6210\u5409\u4E8B\u843D\u7A7A\u3002\u6613\u53D1\u4E89\u6597\u51B2\u7A81\uFF0C\u6709\u4EBA\u6363\u4E71\u7834\u574F\u3002" },
    \u7678\u52A0\u8F9B: { name: "\u7F51\u76D6\u5929\u7262", type: "\u51F6", desc: "\u6781\u51F6\u683C\u5C40\u3002\u5B98\u53F8\u8D25\u8BC9\uFF0C\u6B7B\u7F6A\u96BE\u9003\u3002\u6D4B\u75C5\u5927\u51F6\u3002\u843D\u5DFD\u5BAB\u5C24\u4E3B\u7262\u72F1\u4E4B\u707E\u3002" },
    \u7678\u52A0\u58EC: { name: "\u590D\u89C1\u87A3\u86C7", type: "\u51F6", desc: "\u5AC1\u5A36\u91CD\u5A5A\uFF0C\u540E\u5AC1\u53EF\u80FD\u65E0\u5B50\u3002\u4E8B\u7269\u53CD\u590D\u6CE2\u6298\uFF0C\u53EF\u80FD\u66F4\u6362\u5408\u4F5C\u65B9\u3002\u91CD\u590D\u72AF\u9519\u4E0D\u6539\u3002" },
    \u7678\u52A0\u7678: { name: "\u5929\u7F51\u56DB\u5F20", type: "\u5927\u51F6", desc: "\u5929\u7F51\u4F0F\u541F\u3002\u5929\u7F51\u56DB\u5F20\u4E07\u7269\u53D7\u56F0\uFF0C\u6C89\u6EBA\u4E0D\u80FD\u81EA\u62D4\u3001\u8BF8\u4E8B\u56F0\u987F\u3002\u4E3B\u6C34\u707E\u3002" }
  };

  // src/data/ge_ju_duan_yu.json
  var ge_ju_duan_yu_default = {
    \u5409\u683C: [
      {
        name: "\u4E09\u5947\u5347\u6BBF",
        condition: "\u4E59\u5947\u843D\u97073\u5BAB / \u4E19\u5947\u843D\u79BB9\u5BAB / \u4E01\u5947\u843D\u51517\u5BAB",
        desc: "\u4E09\u5947\u56DE\u5230\u672C\u4F4D\u6B63\u5BAB\uFF0C\u5982\u8D35\u4EBA\u5347\u6BBF\u3002\u4E59\u6728\u5F52\u4E1C\u65B9\u9707\u5BAB\uFF08\u65E5\u51FA\u6276\u6851\uFF09\uFF0C\u4E19\u706B\u5F52\u5357\u65B9\u79BB\u5BAB\uFF08\u6708\u7167\u7AEF\u95E8\uFF09\uFF0C\u4E01\u706B\u5F52\u897F\u65B9\u5151\u5BAB\uFF08\u661F\u89C1\u897F\u65B9\uFF09\u3002\u767E\u4E8B\u53EF\u4E3A\uFF0C\u5229\u4E0A\u5B98\u8D74\u4EFB\u3001\u6C42\u8D22\u7948\u798F\u3001\u8003\u8BD5\u89C1\u8D35\u3002\u52A0\u4E09\u5409\u95E8\u66F4\u5409\u3002"
      },
      {
        name: "\u4E09\u5947\u5F97\u4F7F",
        condition: "\u4E09\u5947+\u503C\u4F7F\u95E8\u540C\u5BAB / \u4E09\u5947+\u5BF9\u5E94\u516D\u4EEA",
        desc: "\u4E09\u5947\u5F97\u5230\u503C\u4F7F\u95E8\u6216\u5BF9\u5E94\u516D\u4EEA\u7684\u9A71\u4F7F\u3002\u4E59+\u5DF1/\u8F9B, \u4E19+\u620A/\u5E9A, \u4E01+\u58EC/\u7678\u3002\u4E09\u5947\u5F97\u529B\u5E72\u5C06\uFF0C\u767E\u4E8B\u7686\u53EF\uFF0C\u65E0\u5409\u95E8\u4E5F\u6709\u5C0F\u52A9\u3002\u5F97\u9053\u591A\u52A9\u3001\u62E5\u6709\u5F97\u529B\u5E72\u5C06\u3002"
      },
      {
        name: "\u5947\u6E38\u7984\u4F4D",
        condition: "\u4E59\u843D\u97073/\u5DFD4 / \u4E19\u843D\u5DFD4/\u79BB9 / \u4E01\u843D\u79BB9/\u51517",
        desc: "\u4E09\u5947\u6E38\u5230\u5341\u5E72\u5EFA\u7984\u4E4B\u4F4D\u3002\u4E59\u7984\u5728\u536F(\u97073)\uFF0C\u4E19\u7984\u5728\u5DF3(\u5DFD4)\uFF0C\u4E01\u7984\u5728\u5348(\u79BB9)\u3002\u5982\u5408\u4E09\u5409\u95E8\u5219\u5927\u5409\u5927\u5229\uFF0C\u5229\u6C42\u5B98\u3001\u6C42\u8D22\u3001\u8FC1\u79FB\uFF0C\u8D22\u5BCC\u5145\u76C8\u4E4B\u8C61\u3002"
      },
      {
        name: "\u7389\u5973\u5B88\u95E8",
        condition: "\u503C\u4F7F\u95E8\u843D\u5BAB + \u5730\u76D8\u4E01\u5947",
        desc: "\u4E01\u4E3A\u7389\u5973\u3002\u503C\u4F7F\u95E8\u6B63\u597D\u98DE\u5230\u5730\u76D8\u4E01\u6240\u5728\u5BAB\u4F4D\uFF0C\u7389\u5973\u6697\u4E2D\u62A4\u4F51\u3002\u6781\u5229\u5A5A\u59FB\u3001\u5BB4\u4F1A\u3001\u559C\u4E50\u3001\u548C\u5408\u3001\u9634\u79C1\u4E4B\u4E8B\uFF0C\u4E07\u4E8B\u9042\u5FC3\u3002\u6709\u8D35\u4EBA\u6697\u4E2D\u76F8\u52A9\u3002"
      },
      {
        name: "\u5947\u4EEA\u76F8\u5408",
        condition: "\u4E59+\u5E9A / \u4E19+\u8F9B / \u4E01+\u58EC / \u620A+\u7678 / \u7532+\u5DF1",
        desc: "\u5929\u5730\u76D8\u5929\u5E72\u4E94\u5408\u3002\u4E59\u5E9A\u5408(\u4EC1\u4E49\u4E4B\u5408)\u3001\u4E19\u8F9B\u5408(\u5A01\u5236\u4E4B\u5408)\u3001\u4E01\u58EC\u5408(\u6DEB\u6CC6\u4E4B\u5408)\u3001\u620A\u7678\u5408(\u65E0\u60C5\u4E4B\u5408)\u3002\u5F97\u5409\u95E8\u5219\u4E07\u4E8B\u548C\u5408\uFF0C\u5229\u4E8E\u4EA4\u6613\u3001\u5408\u4F5C\u3001\u548C\u89E3\u3002"
      },
      {
        name: "\u95E8\u751F\u5BAB",
        condition: "\u95E8\u4E94\u884C\u751F\u5BAB\u4E94\u884C",
        desc: "\u4EBA\u4E8B(\u95E8)\u4E3B\u52A8\u751F\u65FA\u73AF\u5883(\u5BAB)\u3002\u6709\u4ED8\u51FA\u6709\u56DE\u62A5,\u987A\u6C34\u63A8\u821F\u3002\u884C\u52A8\u4E0E\u73AF\u5883\u548C\u8C10,\u505A\u4E8B\u987A\u8FBE\u3002\u52A0\u4E09\u5947\u66F4\u5409\u3002"
      },
      {
        name: "\u5BAB\u751F\u95E8",
        condition: "\u5BAB\u4E94\u884C\u751F\u95E8\u4E94\u884C",
        desc: "\u73AF\u5883(\u5BAB)\u4E3B\u52A8\u751F\u65FA\u4EBA\u4E8B(\u95E8)\u3002\u5929\u964D\u597D\u8FD0\u3001\u5F97\u8D35\u4EBA\u76F8\u52A9\u3001\u6BEB\u4E0D\u8D39\u529B\u3002\u73AF\u5883\u52A9\u529B,\u4E07\u4E8B\u5982\u610F\u3002\u5927\u5409\u4E4B\u683C\u3002"
      },
      {
        name: "\u4E59\u5947\u5F97\u4F7F",
        condition: "\u4E59+\u5F00\u95E8",
        desc: "\u65E5\u5947\u4E34\u5F00\u95E8,\u767E\u4E8B\u7686\u5409\u3002\u8C0B\u4E8B\u53EF\u6210,\u51FA\u884C\u6709\u5229\u3002\u65E5\u5947\u5F97\u5F00\u95E8\u4E4B\u529B,\u4E3A\u5929\u5730\u4EBA\u4E09\u624D\u5408\u4E00\u3002"
      },
      {
        name: "\u4E19\u5947\u5F97\u4F7F",
        condition: "\u4E19+\u4F11\u95E8",
        desc: "\u6708\u5947\u4E34\u4F11\u95E8,\u8D22\u559C\u53CC\u5168\u3002\u5229\u4E8E\u6C42\u8D22\u3001\u8BBF\u53CB\u3002\u6708\u5947\u5F97\u4F11\u95E8\u4E4B\u529B,\u548C\u6C14\u751F\u8D22\u3002"
      },
      {
        name: "\u4E01\u5947\u5F97\u4F7F",
        condition: "\u4E01+\u751F\u95E8",
        desc: "\u661F\u5947\u4E34\u751F\u95E8,\u6587\u4E66\u9042\u610F\u3002\u5229\u4E8E\u8003\u8BD5\u3001\u6C42\u804C\u3002\u661F\u5947\u5F97\u751F\u95E8\u6276\u52A9,\u6587\u660C\u5927\u5229\u3002"
      },
      {
        name: "\u5929\u9041",
        condition: "\u4E19+\u751F\u95E8+\u5730\u76D8\u4E01",
        desc: "\u5929\u76D8\u4E19\u5947+\u751F\u95E8+\u5730\u76D8\u4E01\u5947\u3002\u53CC\u706B\u5947\u4F1A\u4E8E\u751F\u95E8,\u65E5\u6708\u4E4B\u7CBE\u540C\u8F89\u3001\u9633\u6C14\u6781\u76DB\u3002\u5927\u5409,\u6700\u5229\u5347\u8FC1\u3001\u6C42\u8D22\u3001\u51FA\u5F81\u3001\u9762\u89C1\u8D35\u4EBA,\u6240\u5411\u62AB\u9761\u3002"
      },
      {
        name: "\u5730\u9041",
        condition: "\u4E59+\u5F00\u95E8+\u5730\u76D8\u5DF1",
        desc: "\u5929\u76D8\u4E59\u5947+\u5F00\u95E8+\u5730\u76D8\u516D\u5DF1\u3002\u65E5\u7CBE\u5165\u660E\u5802,\u5927\u5409\u3002\u6700\u5229\u5EFA\u9020\u3001\u5B89\u8425\u624E\u5BE8\u3001\u57CB\u4F0F\u3001\u9632\u5B88\u3002\u5728\u6B64\u65B9\u9690\u853D,\u654C\u4EBA\u65E0\u6CD5\u5BDF\u89C9\u3002"
      },
      {
        name: "\u4EBA\u9041",
        condition: "\u4E01+\u4F11\u95E8+\u592A\u9634",
        desc: "\u5929\u76D8\u4E01\u5947+\u4F11\u95E8+\u592A\u9634\u3002\u661F\u5947\u5408\u4F11\u95E8\u4E34\u592A\u9634,\u6781\u5EA6\u548C\u8C10\u3002\u5927\u5409,\u6700\u5229\u548C\u8C08\u3001\u76F8\u4EB2\u3001\u7ED3\u4EA4\u8D35\u4EBA\u3001\u5BC6\u8C0B\u6C42\u8D24\u3002"
      },
      {
        name: "\u98CE\u9041",
        condition: "\u4E59+\u5409\u95E8+\u5DFD\u56DB\u5BAB",
        desc: "\u5929\u76D8\u4E59\u5947+\u5F00/\u4F11/\u751F\u4E09\u5409\u95E8+\u5DFD\u56DB\u5BAB(\u98CE\u4F4D)\u3002\u4E59\u6728\u5F97\u98CE\u4F4D\u4E4B\u52A9,\u5229\u4E8E\u987A\u6C34\u63A8\u821F\u3001\u501F\u98CE\u4E4B\u52BF\u653B\u51FB\u3001\u4F20\u64AD\u4FE1\u606F\u3001\u5FEB\u901F\u884C\u52A8\u3002"
      },
      {
        name: "\u4E91\u9041",
        condition: "\u4E59+\u5409\u95E8+\u5730\u76D8\u8F9B",
        desc: "\u5929\u76D8\u4E59\u5947+\u5F00/\u4F11/\u751F\u4E09\u5409\u95E8+\u5730\u76D8\u516D\u8F9B\u3002\u4E91\u96FE\u853D\u65E5,\u5229\u4E8E\u9690\u85CF\u884C\u8E2A\u3001\u6697\u4E2D\u6C42\u53D8\u3001\u8BA9\u5BF9\u624B\u770B\u4E0D\u6E05\u771F\u5B9E\u610F\u56FE\u3002"
      },
      {
        name: "\u9F99\u9041",
        condition: "\u4E59+\u5409\u95E8+\u574E\u4E00\u5BAB",
        desc: "\u5929\u76D8\u4E59\u5947+\u5F00/\u4F11/\u751F\u4E09\u5409\u95E8+\u574E\u4E00\u5BAB(\u6C34\u4F4D)\u3002\u9752\u9F99\u5165\u6D77,\u5145\u6EE1\u53D8\u9769\u98A0\u8986\u4E4B\u529B\u3002\u4E0A\u5409,\u5229\u6C34\u4E0A\u4F5C\u4E1A\u3001\u7948\u96E8\u3001\u7A81\u7834\u56F0\u5883\u3001\u521B\u65B0\u53D8\u9769\u3002"
      },
      {
        name: "\u864E\u9041",
        condition: "\u4E59+\u5409\u95E8+\u5730\u76D8\u8F9B+\u826E\u516B\u5BAB",
        desc: "\u5929\u76D8\u4E59\u5947+\u5409\u95E8+\u5730\u76D8\u516D\u8F9B+\u826E\u516B\u5BAB(\u5C71\u4F4D)\u3002\u653E\u864E\u5F52\u5C71,\u4E3B\u5A01\u731B\u5F3A\u608D\u3002\u5229\u5C71\u5730\u4F5C\u6218\u3001\u9632\u5B88\u3001\u62B5\u5FA1\u3001\u62DB\u5175\u4E70\u9A6C\u3002"
      },
      {
        name: "\u795E\u9041",
        condition: "\u4E19+\u751F\u95E8+\u4E5D\u5929",
        desc: "\u5929\u76D8\u4E19\u5947+\u751F\u95E8+\u4E5D\u5929\u3002\u4E19\u4E3A\u592A\u9633\u5149\u660E\u3001\u751F\u95E8\u4E07\u7269\u751F\u53D1\u3001\u4E5D\u5929\u5F00\u5F20\u52BF\u529B\u3002\u5927\u5409,\u795E\u660E\u5E87\u4F51\u3002\u5229\u4E3B\u52A8\u51FA\u51FB\u3001\u796D\u7940\u3001\u731B\u70C8\u653B\u52BF\u3002"
      },
      {
        name: "\u9B3C\u9041",
        condition: "\u4E01+\u675C\u95E8+\u4E5D\u5730",
        desc: "\u5929\u76D8\u4E01\u5947+\u675C\u95E8+\u4E5D\u5730\u3002\u4E01\u4E3A\u6697\u706B\u3001\u675C\u95E8\u5C01\u95ED\u9690\u533F\u3001\u4E5D\u5730\u6F5C\u4F0F\u4E4B\u5730\u3002\u5229\u6697\u4E2D\u884C\u4E8B\u3001\u60C5\u62A5\u6536\u96C6\u3001\u9690\u533F\u673A\u5BC6\u3001\u8EB2\u907F\u707E\u7978\u3002"
      },
      {
        name: "\u771F\u8BC8",
        condition: "\u5F00/\u4F11/\u751F\u95E8+\u4E09\u5947+\u592A\u9634",
        desc: "\u4E09\u5409\u95E8\u5408\u4E09\u5947\u4E34\u592A\u9634\u3002\u592A\u9634\u4E3B\u6697\u4E2D\u8C0B\u5212\u3002\u4E0A\u5409,\u5229\u65BD\u6069\u3001\u9690\u9041\u3001\u7948\u7977\u3001\u6C42\u4ED9\u3001\u5BC6\u8C0B\u3002\u5982\u540C\u6697\u5EA6\u9648\u4ED3,\u8868\u9762\u5E73\u9759\u6697\u4E2D\u8FD0\u4F5C\u3002"
      },
      {
        name: "\u91CD\u8BC8",
        condition: "\u5F00/\u4F11/\u751F\u95E8+\u4E09\u5947+\u4E5D\u5730",
        desc: "\u4E09\u5409\u95E8\u5408\u4E09\u5947\u4E34\u4E5D\u5730\u3002\u4E5D\u5730\u4E3B\u539A\u91CD\u7A33\u56FA\u3002\u4E0A\u5409,\u5229\u957F\u671F\u6218\u7565\u3001\u8D22\u5BCC\u79EF\u7D2F\u3001\u8BBE\u4F0F\u57CB\u4F0F\u3001\u51FA\u5E08\u8FDC\u5F81\u3002\u4EE5\u4E0D\u53D8\u5E94\u4E07\u53D8\u3002"
      },
      {
        name: "\u4F11\u8BC8",
        condition: "\u5F00/\u4F11/\u751F\u95E8+\u4E09\u5947+\u516D\u5408",
        desc: "\u4E09\u5409\u95E8\u5408\u4E09\u5947\u4E34\u516D\u5408\u3002\u516D\u5408\u4E3B\u548C\u8C10\u5408\u4F5C\u3002\u4E0A\u5409,\u5229\u516C\u5173\u8C08\u5224\u3001\u5408\u4F5C\u3001\u5AC1\u5A36\u3001\u8FDC\u884C\u3002\u501F\u529B\u6253\u529B,\u4E0D\u6218\u800C\u5C48\u4EBA\u4E4B\u5175\u3002"
      },
      {
        name: "\u5929\u5047",
        condition: "\u666F\u95E8+\u4E09\u5947+\u4E5D\u5929",
        desc: "\u666F\u95E8\u5408\u4E09\u5947\u4E34\u4E5D\u5929\u3002\u4E5D\u5929\u4E3B\u9AD8\u8FDC\u5F20\u626C\u3002\u4E0A\u5409,\u53EF\u501F\u5929\u4E4B\u52BF\u5927\u5F20\u65D7\u9F13\u3002\u5229\u4E89\u6218\u3001\u8BC9\u8BBC\u3001\u89C1\u8D35\u3001\u6C42\u5B98\u3001\u4E0A\u4E66\u3001\u732E\u7B56\u3002"
      },
      {
        name: "\u5730\u5047",
        condition: "\u675C\u95E8+\u4E01/\u5DF1/\u7678+\u4E5D\u5730/\u592A\u9634/\u516D\u5408",
        desc: "\u675C\u95E8\u5408\u9634\u5E72\u4E34\u9634\u795E\u3002\u53D6\u8C61\u6781\u9634,\u5229\u9ED1\u7BB1\u4F5C\u4E1A\u3001\u6697\u4E2D\u7B56\u5212\u3001\u884C\u95F4\u63A2\u79C1\u3001\u8EB2\u85CF\u9690\u533F\u3002\u5982\u91D1\u8749\u8131\u58F3\u3002"
      },
      {
        name: "\u4EBA\u5047",
        condition: "\u60CA\u95E8+\u4E01/\u5DF1/\u7678+\u516D\u5408",
        desc: "\u60CA\u95E8\u5408\u9634\u5E72\u4E34\u516D\u5408\u3002\u60CA\u95E8\u4E3B\u53E3\u820C,\u516D\u5408\u4E3B\u8054\u7EDC\u3002\u5229\u6563\u5E03\u865A\u5047\u60C5\u62A5\u3001\u6355\u6349\u9003\u4EA1\u3001\u8C08\u5224\u5FC3\u7406\u6218\u3002\u771F\u5047\u96BE\u8FA8\u3002"
      },
      {
        name: "\u795E\u5047",
        condition: "\u4F24\u95E8+\u4E01/\u5DF1/\u7678+\u4E5D\u5929",
        desc: "\u4F24\u95E8\u5408\u9634\u5E72\u4E34\u4E5D\u5929\u3002\u5229\u796D\u7940\u3001\u501F\u7528\u5929\u610F\u6216\u4E0D\u53EF\u6297\u529B\u63A9\u76D6\u4EBA\u4E3A\u64CD\u4F5C,\u5236\u9020\u5047\u8C61\u8FF7\u60D1\u5FC3\u667A\u3002"
      },
      {
        name: "\u9B3C\u5047",
        condition: "\u6B7B\u95E8+\u4E01/\u5DF1/\u7678+\u4E5D\u5730",
        desc: "\u6B7B\u95E8\u5408\u9634\u5E72\u4E34\u4E5D\u5730\u3002\u5229\u8D85\u5EA6\u4EA1\u7075\u3001\u7834\u571F\u4FEE\u8314\u3001\u4F10\u90AA\u5B89\u6C11\u3002\u7F6E\u4E4B\u6B7B\u5730\u800C\u540E\u751F\u3002"
      }
    ],
    \u51F6\u683C: [
      {
        name: "\u516D\u4EEA\u51FB\u5211",
        condition: "\u620A\u843D\u97073(\u5B50\u536F\u5211)/\u5DF1\u843D\u57642(\u620C\u672A\u5211)/\u5E9A\u843D\u826E8(\u7533\u5BC5\u5211)/\u8F9B\u843D\u79BB9(\u5348\u5348\u81EA\u5211)/\u58EC\u843D\u5DFD4(\u8FB0\u8FB0\u81EA\u5211)/\u7678\u843D\u5DFD4(\u5BC5\u5DF3\u5211)",
        desc: "\u516D\u4EEA\u6240\u8574\u542B\u7684\u5730\u652F\u843D\u5165\u76F8\u5211\u7684\u5BAB\u4F4D\u3002\u6781\u51F6,\u4E3B\u8F66\u7978\u3001\u5211\u7F5A\u3001\u53D7\u4F24\u3001\u5927\u7834\u8D22\u3001\u60C5\u7EEA\u6781\u5EA6\u5931\u63A7\u3002\u52A8\u5FC5\u6709\u707E\u4F24\u3002"
      },
      {
        name: "\u4E09\u5947\u5165\u5893",
        condition: "\u4E59\u5165\u57642(\u672A\u5893)/\u4E19\u5165\u4E7E6(\u620C\u5893)/\u4E01\u5165\u826E8(\u4E11\u5893)",
        desc: "\u4E09\u5947\u843D\u5165\u5341\u4E8C\u957F\u751F\u4E4B\u5893\u5E93\u5BAB\u4F4D\u3002\u4E3B\u8BF8\u4E8B\u963B\u6EDE\u4E0D\u901A,\u80FD\u91CF\u574D\u584C\u3002\u65E0\u529B\u3001\u88AB\u56F0\u3001\u660F\u6C89\u3001\u8D44\u91D1\u88AB\u5957\u7262\u3002"
      },
      {
        name: "\u4E09\u5947\u53D7\u5236",
        condition: "\u4E59\u5947\u88AB\u5E9A\u514B/\u4E19\u5947\u88AB\u58EC\u514B/\u4E01\u5947\u88AB\u7678\u514B",
        desc: "\u4E09\u5947\u53D7\u5230\u76F8\u514B\u4E4B\u5E72\u7684\u538B\u5236\u3002\u5947\u80FD\u867D\u5728,\u5374\u88AB\u9501\u4F4F\u65E0\u6CD5\u53D1\u6325\u3002\u4E3B\u8D35\u4EBA\u5E2E\u4E0D\u4E0A\u5FD9,\u80FD\u529B\u53D7\u9650\u3002"
      },
      {
        name: "\u4E59\u5947\u5165\u5893",
        condition: "\u4E59\u5947\u843D\u57642\u5BAB(\u672A\u5893)",
        desc: "\u65E5\u5947\u5165\u672A\u571F\u5893\u5E93\u3002\u4E3B\u8BF8\u4E8B\u963B\u6EDE,\u6587\u4E66\u5EF6\u8FDF,\u8D35\u4EBA\u4E0D\u5E94\u3002"
      },
      {
        name: "\u4E19\u5947\u5165\u5893",
        condition: "\u4E19\u5947\u843D\u4E7E6\u5BAB(\u620C\u5893)",
        desc: "\u6708\u5947\u5165\u620C\u571F\u5893\u5E93\u3002\u4E3B\u8BF8\u4E8B\u963B\u6EDE,\u8D22\u8FD0\u53D7\u963B,\u5149\u660E\u88AB\u63A9\u3002"
      },
      {
        name: "\u4E01\u5947\u5165\u5893",
        condition: "\u4E01\u5947\u843D\u826E8\u5BAB(\u4E11\u5893)",
        desc: "\u661F\u5947\u5165\u4E11\u571F\u5893\u5E93\u3002\u4E3B\u6587\u4E66\u4FE1\u606F\u53D7\u963B,\u8D35\u4EBA\u9690\u9000,\u6D88\u606F\u4E0D\u901A\u3002"
      },
      {
        name: "\u95E8\u8FEB\u5BAB",
        condition: "\u95E8\u4E94\u884C\u514B\u5BAB\u4E94\u884C",
        desc: "\u4EBA\u4E8B(\u95E8)\u514B\u5236\u73AF\u5883(\u5BAB)\u3002\u5F3A\u884C\u4F5C\u4E3A\u3001\u5403\u529B\u4E0D\u8BA8\u597D\u3001\u5F15\u53D1\u73AF\u5883\u53CD\u566C\u3002\u5409\u95E8\u88AB\u8FEB\u5409\u51CF\u534A,\u51F6\u95E8\u88AB\u8FEB\u52A0\u500D\u51F6\u3002"
      },
      {
        name: "\u5BAB\u8FEB\u95E8",
        condition: "\u5BAB\u4E94\u884C\u514B\u95E8\u4E94\u884C",
        desc: "\u73AF\u5883(\u5BAB)\u514B\u5236\u4EBA\u4E8B(\u95E8)\u3002\u5904\u5904\u53D7\u9650\u3001\u6709\u5FD7\u96BE\u4F38\u3001\u88AB\u6253\u538B\u3002\u4E3E\u6B65\u7EF4\u8270\u4E4B\u8C61\u3002"
      },
      {
        name: "\u95E8\u5165\u5893",
        condition: "\u95E8\u4E94\u884C\u5165\u5893\u5E93\u5BAB\u4F4D",
        desc: "\u516B\u95E8\u843D\u5165\u672C\u4E94\u884C\u5893\u5E93\u5BAB\u4F4D\u3002\u706B\u95E8\u5165\u4E7E6,\u6C34\u95E8\u5165\u5DFD4,\u91D1\u95E8\u5165\u826E8,\u6728\u95E8\u5165\u57642,\u571F\u95E8\u5165\u5DFD4\u3002\u4E3B\u884C\u52A8\u53D7\u963B,\u4EBA\u4E8B\u88AB\u56F0\u3002"
      },
      {
        name: "\u661F\u5165\u5893",
        condition: "\u4E5D\u661F\u4E94\u884C\u5165\u5893\u5E93\u5BAB\u4F4D",
        desc: "\u4E5D\u661F\u843D\u5165\u672C\u4E94\u884C\u5893\u5E93\u5BAB\u4F4D\u3002\u4E3B\u5929\u65F6\u4E0D\u5229,\u5916\u90E8\u73AF\u5883\u80FD\u91CF\u8870\u7AED\u3002"
      },
      {
        name: "\u98DE\u5E72\u683C",
        condition: "\u5929\u76D8\u5E9A+\u5730\u76D8\u65E5\u5E72",
        desc: "\u5929\u76D8\u5E9A\u91D1\u8986\u76D6\u65E5\u5E72\u6240\u5728\u5BAB\u4F4D\u3002\u592A\u767D\u5211\u514B\u81EA\u8EAB,\u4E3B\u52A8\u51FA\u51FB\u5FC5\u53D7\u632B\u3002\u51F6,\u6C42\u8C0B\u7834\u8D22\u3001\u75BE\u75C5\u3001\u51FA\u884C\u963B\u9694\u3002"
      },
      {
        name: "\u4F0F\u5E72\u683C",
        condition: "\u5929\u76D8\u65E5\u5E72+\u5730\u76D8\u5E9A",
        desc: "\u65E5\u5E72\u4E3B\u52A8\u98DE\u5230\u5E9A\u91D1\u5934\u4E0A\u3002\u4E3B\u52A8\u649E\u67AA\u53E3,\u81EA\u8EAB\u76F2\u76EE\u51FA\u51FB\u5BFC\u81F4\u53D7\u632B\u3002"
      },
      {
        name: "\u98DE\u5BAB\u683C",
        condition: "\u5929\u76D8\u5E9A\u4E34\u5E74\u5E72\u5BAB\u4F4D",
        desc: "\u5929\u76D8\u5E9A\u91D1\u8986\u5E74\u5E72\u5BAB\u4F4D\u3002\u4E3B\u5F53\u5E74\u5927\u4E8B\u4E0D\u5229\u3002"
      },
      {
        name: "\u4F0F\u5BAB\u683C",
        condition: "\u5730\u76D8\u5E9A\u8986\u65F6\u5E72",
        desc: "\u65F6\u5E72\u5BAB\u4F4D\u88AB\u5E9A\u91D1\u538B\u5236\u3002\u4E3B\u5F53\u524D\u65F6\u8FD0\u88AB\u538B\u3002"
      },
      {
        name: "\u5C81\u683C",
        condition: "\u5929\u76D8\u5E9A+\u5730\u76D8\u5E74\u5E72",
        desc: "\u5E9A\u91D1\u514B\u5236\u592A\u5C81\u3002\u4E00\u5E74\u5927\u5C40\u52A8\u8361,\u957F\u8F88\u51FA\u4E8B\u3002\u4E3B\u5E74\u4E4B\u5927\u51F6\u3002"
      },
      {
        name: "\u6708\u683C",
        condition: "\u5929\u76D8\u5E9A+\u5730\u76D8\u6708\u5E72",
        desc: "\u5E9A\u91D1\u514B\u5236\u6708\u5E72\u3002\u4E3B\u540C\u50DA\u503E\u8F67\u3001\u5E73\u8F88\u51B2\u7A81\u3001\u5144\u5F1F\u4E0D\u548C\u3002\u6708\u4E4B\u5927\u51F6\u3002"
      },
      {
        name: "\u5947\u683C",
        condition: "\u5929\u76D8\u5E9A+\u5730\u76D8\u4E59",
        desc: "\u5E9A\u91D1\u514B\u4E59\u6728(\u592A\u767D\u514B\u65E5\u5947)\u3002\u65E5\u5947\u53D7\u5236,\u9000\u5409\u8FDB\u51F6\u3002\u4E3B\u5978\u4EBA\u593A\u8D22,\u6709\u76D7\u8D3C\u4E4B\u60A3\u3002"
      },
      {
        name: "\u5927\u683C",
        condition: "\u5E9A+\u7678(\u5929\u76D8\u5E9A\u5730\u76D8\u7678)",
        desc: "\u592A\u767D\u4E34\u5929\u7F51,\u5927\u683C\u96BE\u884C\u3002\u5927\u4E8B\u4E0D\u53EF\u4E3A,\u8BF8\u4E8B\u7686\u4E0D\u5229\u3002\u4E3B\u88AB\u6355\u5165\u72F1\u3002"
      },
      {
        name: "\u5C0F\u683C",
        condition: "\u5E9A+\u58EC(\u5929\u76D8\u5E9A\u5730\u76D8\u58EC)",
        desc: "\u592A\u767D\u4E34\u5929\u7262,\u79FB\u8361\u683C\u3002\u5C0F\u4E8B\u6709\u963B,\u8FDC\u884C\u8FF7\u5931\u9053\u8DEF\u3002\u4E3B\u8C0B\u4E8B\u8FC2\u56DE\u66F2\u6298\u3002"
      },
      {
        name: "\u5211\u683C",
        condition: "\u5DF1+\u5E9A",
        desc: "\u5730\u6237\u9022\u592A\u767D\u5211\u683C\u3002\u5E9A\u91D1\u6CC4\u5DF1\u571F\u5165\u5211\u3002\u51E1\u4E8B\u4E0D\u5229,\u4E3B\u5B98\u707E\u5211\u7F5A\u3002\u5229\u4E8E\u6355\u6349\u9003\u72AF\u3002"
      },
      {
        name: "\u6096\u683C",
        condition: "\u4E19\u514B\u8F9B / \u4E19\u8986\u65F6\u95F4\u5E72",
        desc: "\u4E19\u706B\u6096\u9006\u4E4B\u683C\u3002\u8FC7\u4E8E\u6025\u8E81\u628A\u597D\u4E8B\u641E\u4E71\u3002\u4EE5\u4E0B\u72AF\u4E0A,\u79E9\u5E8F\u5927\u4E71\u3001\u9006\u53CD\u505A\u4E8B\u3002\u4E3B\u53CD\u590D\u98A0\u5012\u3002"
      },
      {
        name: "\u5929\u7F51\u56DB\u5F20",
        condition: "\u7678+\u7678 / \u58EC+\u7678\u540C\u5BAB",
        desc: "\u5929\u7F51\u5730\u7F51\u540C\u4E34,\u4E07\u7269\u53D7\u56F0\u3002\u4E07\u4E8B\u4E0D\u901A,\u884C\u52A8\u53D7\u56F0\u3002\u4E3B\u5927\u51F6\u4E4B\u8C61\u3002"
      },
      {
        name: "\u5730\u7F51\u9AD8\u5F20",
        condition: "\u5DF1+\u58EC",
        desc: "\u5730\u6237\u9022\u5929\u7262,\u5730\u7F51\u9AD8\u5F20\u3002\u4E89\u8BBC\u4E0D\u5DF2,\u884C\u4EBA\u5931\u8E2A\u3002\u4E3B\u7262\u72F1\u62D8\u7981\u3002"
      },
      {
        name: "\u8367\u5165\u592A\u767D",
        condition: "\u5929\u76D8\u4E19+\u5730\u76D8\u5E9A",
        desc: "\u6708\u5947\u5165\u592A\u767D\u3002\u706B\u91D1\u4EA4\u6218,\u8D3C\u5FC5\u6765,\u75C5\u8005\u5371,\u8BBC\u5FC5\u8D25\u3002\u4E3A\u5BA2\u8FDB\u5229,\u4E3A\u4E3B\u7834\u8D22\u3002"
      },
      {
        name: "\u592A\u767D\u5165\u8367",
        condition: "\u5929\u76D8\u5E9A+\u5730\u76D8\u4E19",
        desc: "\u592A\u767D\u5165\u6708\u5947\u3002\u4E3A\u5BA2\u5927\u5229,\u4E3A\u4E3B\u4E0D\u5229\u3002\u5B98\u53F8\u8D25\u8BC9,\u51E1\u4E8B\u4E0D\u987A\u3002\u767D\u864E\u7316\u72C2\u4E4B\u52BF\u3002"
      },
      {
        name: "\u4E94\u4E0D\u9047\u65F6",
        condition: "\u65F6\u5E72\u514B\u65E5\u5E72",
        desc: "\u65F6\u67F1\u5929\u5E72\u514B\u65E5\u67F1\u5929\u5E72\u3002\u5F53\u524D\u65F6\u8FB0\u51F6\u9669,\u767E\u4E8B\u4E0D\u5229\u3002\u4E3B\u773C\u524D\u4E4B\u4E8B\u96BE\u6210\u3002"
      },
      {
        name: "\u503C\u7B26\u4F0F\u541F",
        condition: "\u503C\u7B26\u661F\u5F52\u672C\u4F4D\u4E0D\u52A8",
        desc: "\u503C\u7B26\u661F\u843D\u56DE\u539F\u5BAB,\u6781\u9759\u4E4B\u5C40\u3002\u4E3B\u505C\u6EDE\u4E0D\u524D\u3001\u62D6\u5EF6\u8FDF\u7F13\u3001\u5185\u90E8\u75DB\u82E6\u3002\u5B9C\u9759\u5B88\u4E0D\u5B9C\u5984\u52A8\u3002"
      },
      {
        name: "\u4F0F\u541F",
        condition: "\u661F\u95E8\u5F52\u672C\u4F4D",
        desc: "\u4E5D\u661F\u516B\u95E8\u5F52\u56DE\u672C\u4F4D\u3002\u51E1\u4E8B\u5B88\u65E7\u5B89\u5E38,\u4E3B\u8FDF\u7F13\u4E0D\u51B3\u3002\u5B9C\u9759\u5B88\u3002\u5229\u4E3B\u4E0D\u5229\u5BA2\u3002"
      },
      {
        name: "\u53CD\u541F",
        condition: "\u661F\u95E8\u5C45\u5BF9\u51B2\u5BAB\u4F4D",
        desc: "\u4E5D\u661F\u516B\u95E8\u5C45\u5BF9\u51B2\u4F4D(1\u5BF99, 2\u5BF98, 3\u5BF97, 4\u5BF96)\u3002\u51E1\u4E8B\u53CD\u590D\u98A0\u5012,\u901F\u5EA6\u6781\u5FEB,\u7834\u91DC\u6C89\u821F\u3002\u5229\u5BA2\u4E0D\u5229\u4E3B\u3002"
      }
    ]
  };

  // src/data/yong_shen.json
  var yong_shen_default = {
    \u7532: {
      \u672C\u4E49: "\u7532\u8005\uFF0C\u5185\u6709\u6240\u6000\u62B1\u800C\u88AB\u575A\u7532\u4EE5\u81EA\u536B\u4E5F\u3002\u8C61\u8349\u6728\u6234\u5B5A\u7532\u800C\u51FA\uFF0C\u4E07\u7269\u7834\u571F\u800C\u51FA\u4E4B\u8C61\u3002\u9633\u6728\uFF0C\u4E3A\u96F7\u4E3A\u5927\u6811\u3002\u4F4D\u5C45\u4E1C\u65B9\u3002\u4E94\u810F\u53D7\u809D\u4E3B\u7B4B\u548C\u5934\uFF0C\u4F53\u8868\u4E3B\u56DB\u80A2\u3002\u989C\u8272\u9752\u7EFF\u3002\u4E94\u5473\u4E3A\u9178\u3002\u6027\u53EF\u77E5\u9633\u521A\u6B63\u76F4\uFF0C\u80F8\u6000\u5927\u5FD7\uFF0C\u4E3A\u4EBA\u6B63\u4E49\u521A\u76F4\uFF0C\u4E0D\u80AF\u968F\u58F0\u9644\u548C\u3002\u5728\u5947\u95E8\u4E2D\u7532\u4E3A\u5143\u5E05\u9041\u9996\uFF0C\u9690\u4E8E\u516D\u4EEA\u4E4B\u4E0B\u4E0D\u76F4\u63A5\u51FA\u73B0\u3002\u7532\u5B57\u5F62\u5982\u94E0\u7532\u5305\u88F9\uFF0C\u4EE3\u8868\u4FDD\u62A4\u3001\u786C\u58F3\u3001\u7B2C\u4E00",
      \u4E94\u884C: "\u6728",
      \u9634\u9633: "\u9633",
      \u65B9\u4F4D: "\u4E1C\u65B9",
      \u661F\u5BBF: "\u6728\u661F\u3001\u96F7\u661F\u3001\u5C81\u661F",
      \u6027\u683C: "\u4EC1\u6148\u6B63\u76F4\uFF0C\u6709\u9886\u5BFC\u529B\uFF0C\u505A\u4E8B\u6709\u4E3B\u89C1\uFF0C\u4F46\u56FA\u6267\u5DF1\u89C1\u3002\u80F8\u6000\u5927\u5FD7\uFF0C\u5802\u5802\u6B63\u6B63",
      \u957F\u751F: "\u957F\u751F\u5728\u4EA5\uFF0C\u6C90\u6D74\u5728\u5B50\uFF0C\u51A0\u5E26\u5728\u4E11\uFF0C\u4E34\u5B98\u5728\u5BC5\uFF0C\u5E1D\u65FA\u5728\u536F\uFF0C\u8870\u5728\u8FB0\uFF0C\u75C5\u5728\u5DF3\uFF0C\u6B7B\u5728\u5348\uFF0C\u5893\u5728\u672A\uFF0C\u7EDD\u5728\u7533\uFF0C\u80CE\u5728\u9149\uFF0C\u517B\u5728\u620C",
      \u6982\u5FF5: "\u9886\u5BFC\u3001\u7EDF\u5E05\u3001\u9996\u9886\u3001\u7B2C\u4E00\u3001\u5F00\u7AEF\u3001\u5143\u9996\u3001\u4FDD\u62A4\u3001\u94E0\u7532\u3001\u786C\u58F3\u3001\u6B63\u5927\u5149\u660E\u3001\u8D77\u59CB\u3001\u5934\u540D",
      \u5929\u65F6: "\u96F7\u3001\u65F1\u5929\u3001\u6625\u5929\u3001\u4E1C\u98CE\u3001\u66B4\u98CE\u3001\u6625\u96F7\u3001\u6E05\u660E",
      \u5730\u7406: "\u68EE\u6797\u3001\u9AD8\u5C71\u3001\u680B\u6881\u3001\u5927\u8DEF\u3001\u4E1C\u65B9\u3001\u9AD8\u5730\u3001\u6811\u6797\u3001\u539F\u91CE",
      \u5EFA\u7B51: "\u9AD8\u697C\u3001\u5927\u53A6\u3001\u5BAB\u6BBF\u3001\u653F\u5E9C\u5927\u697C\u3001\u7EAA\u5FF5\u7891\u3001\u7960\u5802\u3001\u57CE\u95E8",
      \u4EBA\u7269: "\u603B\u7EDF\u3001\u5143\u9996\u3001\u9886\u5BFC\u8005\u3001\u521B\u59CB\u4EBA\u3001\u8463\u4E8B\u957F\u3001\u6307\u6325\u5B98\u3001\u5C06\u519B\u3001\u5144\u957F\u3001\u540D\u4EBA",
      \u5F62\u6001: "\u76F4\u957F\u3001\u9AD8\u5927\u9B41\u68A7\u3001\u9762\u8272\u9752\u9EC4\u3001\u4F53\u683C\u5065\u58EE\u3001\u65B9\u6B63\u521A\u76F4",
      \u6027\u60C5: "\u6B63\u76F4\u5584\u826F\u3001\u5A01\u4E25\u6709\u529B\u3001\u597D\u95E8\u9762\u3001\u80F8\u6000\u5927\u5FD7\u3001\u56FA\u6267\u5DF1\u89C1\u3001\u5B81\u6298\u4E0D\u5F2F",
      \u4EBA\u4F53: "\u5934\u3001\u809D\u80C6\u3001\u6BDB\u53D1\u3001\u7ECF\u7EDC\u3001\u7B4B\u9AA8\u3001\u56DB\u80A2\u3001\u795E\u7ECF\u7CFB\u7EDF",
      \u9759\u7269: "\u680B\u6881\u4E4B\u6750\u3001\u5927\u6811\u3001\u9178\u5473\u98DF\u54C1\u3001\u6728\u6750\u3001\u5BB6\u5177\u3001\u68FA\u6728\u3001\u9F99\u67F1\u3001\u65D7\u6746\u3001\u5927\u578B\u6728\u5668",
      \u989C\u8272: "\u9752\u8272\u3001\u7EFF\u8272",
      \u5947\u95E8\u89D2\u8272: "\u7532\u4E3A\u9041\u9996\uFF0C\u4E3A\u5341\u5E72\u4E4B\u5E05\u3002\u7532\u7EDF\u9886\u516D\u4EEA\uFF0C\u9041\u4E8E\u516D\u4EEA\u4E4B\u4E0B\u4E0D\u51FA\u73B0\u4E8E\u5929\u5730\u76D8\u3002\u7532\u5B50\u9041\u620A\u3001\u7532\u620C\u9041\u5DF1\u3001\u7532\u7533\u9041\u5E9A\u3001\u7532\u5348\u9041\u8F9B\u3001\u7532\u8FB0\u9041\u58EC\u3001\u7532\u5BC5\u9041\u7678"
    },
    \u4E59: {
      \u672C\u4E49: "\u4E59\u8005\uFF0C\u4E07\u7269\u66F2\u6298\u751F\u957F\u4E5F\u3002\u8C61\u8349\u6728\u66F2\u6298\u521D\u51FA\u4E4B\u5F62\uFF0C\u67D4\u5F31\u5F2F\u66F2\u3002\u9634\u6728\uFF0C\u4E3A\u98CE\u4E3A\u82B1\u8349\u3002\u4F4D\u5C45\u4E1C\u65B9\u3002\u4E94\u810F\u53D7\u809D\u4E3B\u7B4B\u548C\u9888\uFF0C\u4F53\u8868\u4E3B\u5934\u53D1\u548C\u9888\u9879\u3002\u989C\u8272\u78A7\u7EFF\u3002\u4E94\u5473\u4E3A\u9178\u3002\u6027\u53EF\u77E5\u9634\u67D4\u97E7\u6E29\uFF0C\u5916\u67D4\u5185\u521A\u3002\u5728\u5947\u95E8\u4E2D\u4E59\u4E3A\u65E5\u5947\uFF08\u4E09\u5947\u4E4B\u4E00\uFF09\uFF0C\u53C8\u79F0\u5929\u4E59\u8D35\u4EBA\u3002\u4E59\u5B57\u5F62\u5982\u5F2F\u66F2\u7684\u85E4\u8513\uFF0C\u4EE3\u8868\u66F2\u6298\u3001\u5F2F\u7ED5\u3001\u67D4\u97E7",
      \u4E94\u884C: "\u6728",
      \u9634\u9633: "\u9634",
      \u65B9\u4F4D: "\u4E1C\u65B9",
      \u661F\u5BBF: "\u6728\u661F\u3001\u592A\u9634\u661F",
      \u6027\u683C: "\u67D4\u987A\u6E29\u548C\uFF0C\u5916\u67D4\u5185\u521A\uFF0C\u5584\u4E8E\u5468\u65CB\u53D8\u901A\u3002\u4E3A\u4EBA\u8C28\u614E\uFF0C\u5584\u4E8E\u5BDF\u8A00\u89C2\u8272",
      \u957F\u751F: "\u957F\u751F\u5728\u5348\uFF0C\u6C90\u6D74\u5728\u5DF3\uFF0C\u51A0\u5E26\u5728\u8FB0\uFF0C\u4E34\u5B98\u5728\u536F\uFF0C\u5E1D\u65FA\u5728\u5BC5\uFF0C\u8870\u5728\u4E11\uFF0C\u75C5\u5728\u5B50\uFF0C\u6B7B\u5728\u4EA5\uFF0C\u5893\u5728\u620C\uFF0C\u7EDD\u5728\u9149\uFF0C\u80CE\u5728\u7533\uFF0C\u517B\u5728\u672A",
      \u6982\u5FF5: "\u5F2F\u66F2\u3001\u67D4\u97E7\u3001\u82B1\u5349\u3001\u533B\u836F\u3001\u8F6C\u5F2F\u3001\u66F2\u6298\u3001\u67D4\u7F8E\u3001\u6500\u9644\u3001\u7F20\u7ED5\u3001\u5BC4\u751F\u3001\u8349\u672C\u3001\u4EC1\u6148",
      \u5929\u65F6: "\u6708\u5149\u3001\u6625\u98CE\u3001\u548C\u98CE\u3001\u6E05\u98CE\u3001\u8584\u96FE\u3001\u82B1\u9999\u65F6\u8282\u3001\u5FAE\u96E8",
      \u5730\u7406: "\u82B1\u56ED\u3001\u8349\u5730\u3001\u679C\u56ED\u3001\u83DC\u5730\u3001\u82B1\u5703\u3001\u836F\u5703\u3001\u516C\u56ED\u3001\u704C\u6728\u4E1B\u3001\u7AF9\u6797",
      \u5EFA\u7B51: "\u82B1\u623F\u3001\u6E29\u5BA4\u3001\u51C9\u4EAD\u3001\u8BCA\u6240\u3001\u4E2D\u836F\u94FA\u3001\u7F8E\u5BB9\u9662\u3001\u82B1\u5E97",
      \u4EBA\u7269: "\u59BB\u5B50\u3001\u60C5\u4EBA\u3001\u533B\u751F\u3001\u6587\u4EBA\u3001\u7F8E\u4EBA\u3001\u79D8\u4E66\u3001\u82B1\u5320\u3001\u62A4\u58EB\u3001\u4E2D\u533B\u3001\u8C0B\u58EB",
      \u5F62\u6001: "\u82D7\u6761\u67D4\u7F8E\u3001\u79C0\u4E3D\u5A40\u5A1C\u3001\u9762\u8272\u767D\u51C0\u3001\u4F53\u6001\u7A88\u7A95\u3001\u5F2F\u8170\u9A7C\u80CC\u8005",
      \u6027\u60C5: "\u4EC1\u6148\u6E29\u548C\u3001\u72B9\u8C6B\u4E0D\u51B3\u3001\u4F18\u67D4\u5BE1\u65AD\u3001\u5584\u4E8E\u9002\u5E94\u3001\u5916\u67D4\u5185\u521A\u3001\u5584\u4E8E\u53D8\u901A",
      \u4EBA\u4F53: "\u809D\u3001\u80C6\u3001\u9888\u9879\u3001\u624B\u6307\u3001\u6BDB\u53D1\u3001\u7B4B\u8109\u3001\u8170\u90E8\u3001\u795E\u7ECF\u3001\u5173\u8282",
      \u9759\u7269: "\u82B1\u8349\u3001\u852C\u83DC\u3001\u5E03\u5339\u3001\u4E1D\u7EBF\u3001\u7EF3\u7D22\u3001\u7AF9\u6728\u5236\u54C1\u3001\u85E4\u7F16\u3001\u4E2D\u8349\u836F",
      \u989C\u8272: "\u78A7\u7EFF\u8272\u3001\u6D45\u7EFF\u8272\u3001\u7FE0\u7EFF\u8272",
      \u5947\u95E8\u89D2\u8272: "\u4E59\u4E3A\u65E5\u5947\uFF08\u4E09\u5947\u4E4B\u9996\uFF09\uFF0C\u53C8\u79F0\u5929\u4E59\u8D35\u4EBA\u3002\u4EE3\u8868\u67D4\u987A\u4E4B\u529B\uFF0C\u4E3A\u7532\u4E4B\u59B9\uFF0C\u5584\u4E8E\u8F85\u4F50\u8C0B\u5212\u3002\u4E59\u5947\u5F97\u4F7F\u4E3B\u6587\u4E66\u5229\u8FBE\u3001\u8D35\u4EBA\u5E2E\u6276"
    },
    \u4E19: {
      \u672C\u4E49: "\u4E19\u8005\uFF0C\u8D6B\u8D6B\u592A\u9633\uFF0C\u708E\u708E\u5927\u706B\uFF0C\u4E07\u7269\u7686\u70B3\u7136\u8457\u89C1\u3002\u9633\u706B\uFF0C\u4E3A\u65E5\u4E3A\u7535\u3002\u4F4D\u5C45\u5357\u65B9\u3002\u4E94\u810F\u53D7\u5FC3\u4E3B\u8840\u8109\u548C\u80A9\uFF0C\u4F53\u8868\u4E3B\u989D\u548C\u773C\u3002\u989C\u8272\u8D64\u7EA2\u3002\u4E94\u5473\u4E3A\u82E6\u3002\u6027\u53EF\u77E5\u9633\u5149\u70ED\u70C8\u3001\u5149\u660E\u78CA\u843D\u3002\u5728\u5947\u95E8\u4E2D\u4E19\u4E3A\u6708\u5947\uFF08\u4E09\u5947\u4E4B\u4E8C\uFF09\uFF0C\u4EE3\u8868\u6743\u52BF\u5A01\u731B\u3001\u5927\u4EBA\u7269\u3002\u4E19\u5B57\u5F62\u5982\u5185\u542B\u5149\u660E\uFF0C\u4EE3\u8868\u5149\u660E\u3001\u663E\u8457\u3001\u70B3\u8000\u3001\u5B8F\u5927",
      \u4E94\u884C: "\u706B",
      \u9634\u9633: "\u9633",
      \u65B9\u4F4D: "\u5357\u65B9",
      \u661F\u5BBF: "\u592A\u9633\u661F\u3001\u8367\u60D1\u661F\u3001\u706B\u661F",
      \u6027\u683C: "\u70ED\u60C5\u5954\u653E\uFF0C\u5149\u660E\u78CA\u843D\uFF0C\u6027\u683C\u521A\u70C8\uFF0C\u6025\u8E81\u51B2\u52A8\u3002\u5A01\u4E25\u8D6B\u8D6B\uFF0C\u4E0D\u53EF\u4E00\u4E16",
      \u957F\u751F: "\u957F\u751F\u5728\u5BC5\uFF0C\u6C90\u6D74\u5728\u536F\uFF0C\u51A0\u5E26\u5728\u8FB0\uFF0C\u4E34\u5B98\u5728\u5DF3\uFF0C\u5E1D\u65FA\u5728\u5348\uFF0C\u8870\u5728\u672A\uFF0C\u75C5\u5728\u7533\uFF0C\u6B7B\u5728\u9149\uFF0C\u5893\u5728\u620C\uFF0C\u7EDD\u5728\u4EA5\uFF0C\u80CE\u5728\u5B50\uFF0C\u517B\u5728\u4E11",
      \u6982\u5FF5: "\u5149\u660E\u3001\u5E0C\u671B\u3001\u6743\u5A01\u3001\u663E\u8D6B\u3001\u793C\u4EEA\u3001\u5A01\u4E25\u3001\u5B8F\u5927\u3001\u70B3\u8000\u3001\u7167\u8000\u3001\u6E29\u6696\u3001\u53D1\u5149\u3001\u6B63\u4E49",
      \u5929\u65F6: "\u592A\u9633\u3001\u9633\u5149\u3001\u7535\u5149\u3001\u95EA\u7535\u3001\u5F69\u8679\u3001\u70C8\u65E5\u3001\u65F1\u5929\u3001\u6674\u7A7A",
      \u5730\u7406: "\u89C2\u5149\u533A\u3001\u90FD\u5E02\u3001\u7E41\u534E\u5730\u6BB5\u3001\u5357\u65B9\u3001\u671D\u9633\u5904\u3001\u5E72\u65F1\u4E4B\u5730\u3001\u706B\u5C71",
      \u5EFA\u7B51: "\u7076\u53F0\u3001\u6E38\u4E50\u573A\u3001\u51B6\u70BC\u5382\u3001\u9505\u7089\u623F\u3001\u53D1\u7535\u7AD9\u3001\u7A91\u7089\u3001\u5F71\u9662\u3001\u821E\u53F0",
      \u4EBA\u7269: "\u5E1D\u738B\u3001\u6743\u8D35\u3001\u516C\u4F17\u4EBA\u7269\u3001\u6F14\u5458\u3001\u660E\u661F\u3001\u5C06\u5E05\u3001\u60C5\u4EBA\u3001\u813E\u6C14\u66B4\u70C8\u4E4B\u4EBA",
      \u5F62\u6001: "\u80A5\u5706\u3001\u5706\u8138\u3001\u4F53\u6001\u4E30\u6EE1\u3001\u9762\u8272\u7EA2\u6DA6\u3001\u5149\u5F69\u7167\u4EBA\u3001\u58F0\u97F3\u6D2A\u4EAE",
      \u6027\u60C5: "\u66B4\u70C8\u5F3A\u608D\u3001\u5149\u660E\u78CA\u843D\u3001\u70ED\u60C5\u8C6A\u723D\u3001\u865A\u8363\u6D6E\u534E\u3001\u6025\u8E81\u597D\u6597\u3001\u7231\u51FA\u98CE\u5934",
      \u4EBA\u4F53: "\u5FC3\u810F\u3001\u5C0F\u80A0\u3001\u773C\u775B\u3001\u8840\u6DB2\u3001\u80A9\u8180\u3001\u989D\u5934\u3001\u8840\u538B\u3001\u5507\u820C",
      \u9759\u7269: "\u7535\u5668\u3001\u706F\u5177\u3001\u5F71\u50CF\u5236\u54C1\u3001\u796D\u54C1\u3001\u82E6\u5473\u98DF\u54C1\u3001\u592A\u9633\u80FD\u4EA7\u54C1\u3001\u706B\u5668",
      \u989C\u8272: "\u7EA2\u8272\u3001\u7D2B\u8272\u3001\u7C89\u8272\u3001\u6A59\u7EA2\u8272",
      \u5947\u95E8\u89D2\u8272: "\u4E19\u4E3A\u6708\u5947\uFF08\u4E09\u5947\u4E4B\u4E8C\uFF09\uFF0C\u4EE3\u8868\u5A01\u6743\u3001\u731B\u70C8\u4E4B\u529B\u3002\u5F97\u4E19\u5947\u4E3B\u5927\u6743\u5728\u63E1\u3001\u5B98\u8FD0\u4EA8\u901A\u3002\u4E19\u5947\u5F97\u4F7F\u4E3B\u6743\u52BF\u901A\u8FBE\u3001\u8D35\u4EBA\u663E\u8D6B"
    },
    \u4E01: {
      \u672C\u4E49: "\u4E01\u8005\uFF0C\u8C61\u8349\u6728\u6210\u957F\u58EE\u5B9E\uFF0C\u5982\u4EBA\u4E4B\u6210\u4E01\u3002\u4E94\u884C\u5C5E\u706B\uFF0C\u4E3A\u9634\u706B\uFF0C\u4E3A\u7389\u5973\uFF0C\u4E3A\u817E\u86C7\u3002\u4F4D\u5C45\u5357\u65B9\u3002\u4E94\u810F\u53D7\u75C5\u4E3B\u5FC3\u810F\uFF0C\u4F53\u8868\u4E3B\u80F8\u548C\u820C\u3002\u989C\u8272\u6DE1\u7EA2\u3002\u4E94\u5473\u5389\u5BB3\u3002\u5F62\u4F53\u79C0\u4E3D\u6E05\u9AD8\uFF0C\u5E7D\u5170\u6B8A\u82B3\u3002\u6027\u683C\u548C\u987A\u800C\u6709\u5FC3\u8BA1\uFF0C\u5F97\u4EE4\u5219\u65FA\u76DB\u5802\u7687\uFF0C\u5931\u4EE4\u5219\u95F7\u9A9A\u5AC9\u5992\u3002\u5728\u5947\u95E8\u4E2D\u4E01\u4E3A\u661F\u5947\uFF08\u4E09\u5947\u4E4B\u4E09\uFF09\uFF0C\u4E3A\u7389\u5973\uFF0C\u5728\u611F\u60C5\u8DEF\u4E0A\u5F80\u5F80\u4EE3\u8868\u7B2C\u4E09\u8005\u5973\u6027",
      \u4E94\u884C: "\u706B",
      \u9634\u9633: "\u9634",
      \u65B9\u4F4D: "\u5357\u65B9",
      \u661F\u5BBF: "\u5357\u6781\u661F\u3001\u7389\u5973\u661F\u3001\u70DB\u706B\u661F",
      \u6027\u683C: "\u548C\u987A\u800C\u6709\u5FC3\u8BA1\uFF0C\u5916\u67D4\u5185\u70ED\uFF0C\u806A\u660E\u7075\u5DE7\u3002\u5F97\u4EE4\u5219\u65FA\u76DB\u5802\u7687\uFF0C\u5931\u4EE4\u5219\u95F7\u9A9A\u5AC9\u5992",
      \u957F\u751F: "\u957F\u751F\u5728\u9149\uFF0C\u6C90\u6D74\u5728\u7533\uFF0C\u51A0\u5E26\u5728\u672A\uFF0C\u4E34\u5B98\u5728\u5348\uFF0C\u5E1D\u65FA\u5728\u5DF3\uFF0C\u8870\u5728\u8FB0\uFF0C\u75C5\u5728\u536F\uFF0C\u6B7B\u5728\u5BC5\uFF0C\u5893\u5728\u4E11\uFF0C\u7EDD\u5728\u5B50\uFF0C\u80CE\u5728\u4EA5\uFF0C\u517B\u5728\u620C",
      \u6982\u5FF5: "\u5E0C\u671B\u3001\u5C16\u9510\u3001\u5E26\u523A\u3001\u9876\u5C16\u3001\u7A81\u51FA\u3001\u6587\u660E\u3001\u6559\u5316\u3001\u4FE1\u606F\u3001\u6587\u4E66\u3001\u667A\u6167\u3001\u7075\u5DE7\u3001\u5949\u732E\u3001\u773C\u529B\u3001\u9488\u7078\u3001\u5C0F\u706B\u82D7",
      \u5929\u65F6: "\u661F\u5149\u3001\u6708\u8272\u3001\u706F\u706B\u3001\u95EA\u5149\u3001\u8424\u706B\u3001\u5F69\u971E\u3001\u6D41\u661F",
      \u5730\u7406: "\u4E66\u9662\u3001\u6587\u5316\u533A\u3001\u5E99\u5B87\u3001\u56FE\u4E66\u9986\u3001\u6587\u5316\u4E2D\u5FC3\u3001\u70DB\u5149\u665A\u5BB4\u3001\u5357\u65B9",
      \u5EFA\u7B51: "\u7089\u7076\u3001\u706F\u5854\u3001\u5F71\u9662\u3001\u8721\u70DB\u5382\u3001\u5B9E\u9A8C\u5BA4\u3001\u7814\u7A76\u6240\u3001\u591C\u603B\u4F1A",
      \u4EBA\u7269: "\u6587\u4EBA\u3001\u5C11\u5973\u3001\u79D8\u4E66\u3001\u4FE1\u4F7F\u3001\u4F5C\u5BB6\u3001\u987E\u95EE\u3001\u901A\u8BAF\u5458\u3001\u60C5\u5987\u3001\u7B2C\u4E09\u8005\u3001\u7389\u5973\u3001\u9488\u7078\u5E08",
      \u5F62\u6001: "\u79C0\u4E3D\u7AEF\u6B63\u3001\u9762\u7EA2\u5507\u7EA2\u3001\u8EAB\u6750\u7EA4\u7EC6\u3001\u773C\u795E\u7075\u52A8\u3001\u5F62\u4F53\u79C0\u4E3D\u6E05\u9AD8",
      \u6027\u60C5: "\u6E29\u67D4\u4F53\u8D34\u3001\u591A\u6101\u5584\u611F\u3001\u5584\u4E8E\u6D1E\u5BDF\u3001\u806A\u6167\u7075\u654F\u3001\u542B\u84C4\u5185\u655B\u3001\u548C\u987A\u6709\u5FC3\u8BA1\u3001\u5584\u4E8E\u7B97\u8BA1",
      \u4EBA\u4F53: "\u5FC3\u810F\u3001\u773C\u775B\u3001\u820C\u5934\u3001\u8840\u6DB2\u3001\u9F7F\u7259\u3001\u5507\u3001\u4E73\u623F\u3001\u795E\u7ECF\u672B\u68A2",
      \u9759\u7269: "\u706F\u706B\u3001\u8721\u70DB\u3001\u4FE1\u4EF6\u3001\u6587\u4E66\u3001\u624B\u673A\u3001\u6253\u706B\u673A\u3001\u9999\u70DF\u3001\u9488\u3001\u9489\u5B50\u3001\u56FE\u9489\u3001\u6307\u5357\u9488",
      \u989C\u8272: "\u7D2B\u8272\u3001\u6DE1\u7EA2\u8272\u3001\u7C89\u7EA2\u8272",
      \u5947\u95E8\u89D2\u8272: "\u4E01\u4E3A\u661F\u5947\uFF08\u4E09\u5947\u4E4B\u4E09\uFF09\uFF0C\u53C8\u79F0\u7389\u5973\u3002\u5F97\u4E01\u5947\u4E3B\u6587\u4E66\u4FE1\u606F\u5229\u8FBE\u3001\u901A\u7075\u6167\u609F\u3002\u4E01\u5947\u5F97\u4F7F\u5229\u4E8E\u9634\u8C0B\u7B56\u5212\u3001\u6587\u4E66\u4F20\u9012\u3001\u6697\u4E2D\u884C\u52A8"
    },
    \u620A: {
      \u672C\u4E49: "\u620A\u8005\uFF0C\u8302\u4E5F\uFF0C\u4E07\u7269\u8302\u76DB\u4E4B\u610F\u3002\u9633\u571F\uFF0C\u4E3A\u57CE\u5899\u4E3A\u9AD8\u5C71\u3002\u4F4D\u5C45\u4E2D\u592E\u3002\u4E94\u810F\u53D7\u80C3\u4E3B\u808C\u8089\u548C\u76AE\uFF0C\u4F53\u8868\u4E3B\u808B\u9AA8\u548C\u8179\u58C1\u3002\u989C\u8272\u6DF1\u9EC4\u3002\u4E94\u5473\u4E3A\u7518\u3002\u6027\u53EF\u77E5\u9633\u539A\u91CD\u7EAF\u6734\uFF0C\u7A33\u91CD\u8E0F\u5B9E\u3002\u5728\u5947\u95E8\u4E2D\u620A\u4E3A\u5929\u7984\u3001\u516D\u4EEA\u4E4B\u9996\uFF0C\u4EE3\u8868\u7532\u7684\u66FF\u8EAB\uFF08\u7532\u5B50\u9041\u620A\uFF09,\u662F\u503C\u7B26\u3001\u8D22\u661F\u3001\u8D44\u672C\u3002\u620A\u5B57\u5F62\u5982\u6208\u5B88\u57CE,\u4EE3\u8868\u57CE\u9632\u3001\u5B88\u536B\u3001\u8D44\u672C\u3001\u94B1\u8D22",
      \u4E94\u884C: "\u571F",
      \u9634\u9633: "\u9633",
      \u65B9\u4F4D: "\u4E2D\u592E",
      \u661F\u5BBF: "\u571F\u661F\u3001\u9547\u661F",
      \u6027\u683C: "\u539A\u91CD\u5FE0\u5B9E\u3001\u6C89\u7A33\u8E0F\u5B9E\u3001\u56FA\u6267\u4FDD\u5B88\u3002\u4E3A\u4EBA\u8BDA\u4FE1\u800C\u65B9\u6B63\uFF0C\u4F46\u53CD\u5E94\u8FDF\u7F13",
      \u957F\u751F: "\u957F\u751F\u5728\u5BC5\uFF0C\u6C90\u6D74\u5728\u536F\uFF0C\u51A0\u5E26\u5728\u8FB0\uFF0C\u4E34\u5B98\u5728\u5DF3\uFF0C\u5E1D\u65FA\u5728\u5348\uFF0C\u8870\u5728\u672A\uFF0C\u75C5\u5728\u7533\uFF0C\u6B7B\u5728\u9149\uFF0C\u5893\u5728\u620C\uFF0C\u7EDD\u5728\u4EA5\uFF0C\u80CE\u5728\u5B50\uFF0C\u517B\u5728\u4E11",
      \u6982\u5FF5: "\u8D44\u672C\u3001\u94B1\u8D22\u3001\u4ED3\u5E93\u3001\u57CE\u6C60\u3001\u539A\u5B9E\u3001\u7A33\u56FA\u3001\u5B88\u62A4\u3001\u8BDA\u4FE1\u3001\u5927\u5757\u3001\u96C4\u539A\u3001\u575A\u56FA\u3001\u5824\u575D",
      \u5929\u65F6: "\u9634\u5929\u3001\u973E\u5929\u3001\u6D6E\u4E91\u3001\u5C71\u5C9A\u3001\u9EC4\u6C99\u3001\u6C99\u5C18\u66B4\u3001\u571F\u65FA\u4E4B\u65E5",
      \u5730\u7406: "\u5927\u5C71\u3001\u5824\u575D\u3001\u57CE\u5899\u3001\u5E73\u539F\u3001\u9AD8\u539F\u3001\u77FF\u533A\u3001\u53E4\u57CE\u3001\u8981\u585E",
      \u5EFA\u7B51: "\u57CE\u5899\u3001\u4ED3\u5E93\u3001\u5824\u9632\u3001\u94F6\u884C\u3001\u5927\u578B\u5EFA\u7B51\u3001\u7889\u5821\u3001\u6C34\u575D\u3001\u53E4\u57CE\u697C",
      \u4EBA\u7269: "\u957F\u8F88\u3001\u8D22\u52A1\u4EBA\u5458\u3001\u623F\u4E3B\u3001\u5730\u4E3B\u3001\u4FDD\u7BA1\u5458\u3001\u4F1A\u8BA1\u3001\u94F6\u884C\u5BB6\u3001\u7532\u7684\u66FF\u8EAB",
      \u5F62\u6001: "\u6566\u539A\u65B9\u6B63\u3001\u7C97\u58EE\u77EE\u80D6\u3001\u9762\u9EC4\u808C\u539A\u3001\u6B65\u6001\u6C89\u91CD\u3001\u58EE\u5B9E\u9B41\u68A7",
      \u6027\u60C5: "\u5FE0\u539A\u8001\u5B9E\u3001\u6C89\u9ED8\u5BE1\u8A00\u3001\u7A33\u91CD\u53EF\u9760\u3001\u56FA\u6267\u4FDD\u5B88\u3001\u8BDA\u4FE1\u65B9\u6B63\u3001\u53CD\u5E94\u8FDF\u7F13",
      \u4EBA\u4F53: "\u80C3\u3001\u808B\u9AA8\u3001\u76AE\u80A4\u3001\u808C\u8089\u3001\u80CC\u90E8\u3001\u8179\u58C1\u3001\u9F3B\u6881",
      \u9759\u7269: "\u9676\u74F7\u3001\u571F\u4EA7\u54C1\u3001\u751C\u5473\u98DF\u54C1\u3001\u5EFA\u7B51\u6750\u6599\u3001\u7816\u77F3\u3001\u9EC4\u91D1\u3001\u94B1\u5E01\u3001\u8D44\u4EA7",
      \u989C\u8272: "\u9EC4\u8272\u3001\u68D5\u8272\u3001\u571F\u8272",
      \u5947\u95E8\u89D2\u8272: "\u620A\u4E3A\u516D\u4EEA\u4E4B\u9996\uFF0C\u7532\u5B50\u9041\u4E8E\u620A\u3002\u620A\u5373\u7532\u5B50\uFF0C\u4E3A\u503C\u7B26\u5929\u7984\uFF0C\u4EE3\u8868\u8D22\u661F\u548C\u9886\u5BFC\u6743\u529B\u3002\u620A\u4E3A\u5947\u95E8\u4E2D\u6700\u91CD\u8981\u7684\u516D\u4EEA\uFF0C\u9022\u4E4B\u4E3B\u5BCC\u8D35",
      \u516D\u58EC\u5173\u8054: "\u620A\u5373\u7532\u5B50\uFF0C\u5B50\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u795E\u540E'\u3002\u795E\u540E\u4E3B\u9634\u79C1\u5973\u4EBA\u3001\u540E\u5BAB\u4E4B\u4E8B\u3001\u67D4\u987A\u6697\u6627\u3002\u5B50\u6C34\u4E3A\u81F3\u9634\u4E4B\u4F4D\uFF0C\u4E3B\u591C\u95F4\u3001\u9690\u79D8\u3001\u5973\u6027\u3001\u60C5\u611F\u3001\u751F\u80B2\u3001\u6697\u4E2D\u4E4B\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u620A\u867D\u4E3A\u9633\u571F\u8D22\u661F\uFF0C\u4F46\u5176\u65EC\u9996\u7532\u5B50\u7684\u5B50\u6C34\u7279\u6027\u4F7F\u620A\u517C\u6709\u7384\u5999\u6697\u85CF\u4E4B\u8C61\u2014\u2014\u8D22\u5BCC\u5F80\u5F80\u85CF\u4E8E\u6697\u5904\uFF0C\u5927\u8D22\u4E0D\u9732"
    },
    \u5DF1: {
      \u672C\u4E49: "\u5DF1\u8005\uFF0C\u7EAA\u4E5F\uFF0C\u4E07\u7269\u6709\u5F62\u53EF\u7EAA\u8BC6\u3002\u9634\u571F\uFF0C\u4E3A\u7530\u56ED\u4E3A\u5E73\u5730\u3002\u4F4D\u5C45\u4E2D\u592E\u3002\u4E94\u810F\u53D7\u813E\u4E3B\u8179\u548C\u808C\u8089\u3002\u989C\u8272\u6D45\u9EC4\u3002\u4E94\u5473\u4E3A\u7518\u3002\u6027\u53EF\u77E5\u9634\u67D4\u542B\u84C4\uFF0C\u5FC3\u601D\u7F1C\u5BC6\u3002\u5728\u5947\u95E8\u4E2D\u5DF1\u4E3A\u5730\u6237\u3001\u516D\u4EEA\u4E4B\u4E8C\uFF0C\u4EE3\u8868\u9634\u79C1\u6697\u6627\u3001\u5730\u6237\u5893\u5E93\u3002\u5DF1\u5B57\u5F62\u5982\u5F2F\u66F2\u7EA0\u7F20\u4E4B\u86C7\uFF0C\u4EE3\u8868\u66F2\u6298\u3001\u7F20\u7EF5\u3001\u9634\u79C1\u3001\u6697\u5730",
      \u4E94\u884C: "\u571F",
      \u9634\u9633: "\u9634",
      \u65B9\u4F4D: "\u4E2D\u592E",
      \u661F\u5BBF: "\u571F\u661F\u3001\u5730\u6237",
      \u6027\u683C: "\u6E29\u987A\u8C26\u548C\u3001\u542B\u84C4\u5185\u655B\u3001\u5584\u4E8E\u8C03\u548C\u3002\u5FC3\u601D\u7F1C\u5BC6\u3001\u57CE\u5E9C\u8F83\u6DF1\uFF0C\u4F18\u67D4\u5BE1\u65AD",
      \u957F\u751F: "\u957F\u751F\u5728\u9149\uFF0C\u6C90\u6D74\u5728\u7533\uFF0C\u51A0\u5E26\u5728\u672A\uFF0C\u4E34\u5B98\u5728\u5348\uFF0C\u5E1D\u65FA\u5728\u5DF3\uFF0C\u8870\u5728\u8FB0\uFF0C\u75C5\u5728\u536F\uFF0C\u6B7B\u5728\u5BC5\uFF0C\u5893\u5728\u4E11\uFF0C\u7EDD\u5728\u5B50\uFF0C\u80CE\u5728\u4EA5\uFF0C\u517B\u5728\u620C",
      \u6982\u5FF5: "\u5305\u5BB9\u3001\u517B\u80B2\u3001\u7F20\u7ED5\u3001\u9634\u79C1\u3001\u6742\u4E71\u3001\u67D4\u987A\u3001\u5351\u5FAE\u3001\u7EC6\u788E\u3001\u7530\u4EA7\u3001\u5730\u6237\u3001\u5893\u5E93\u3001\u7EA0\u7F20",
      \u5929\u65F6: "\u9634\u4E91\u3001\u96FE\u6C14\u3001\u6F6E\u6E7F\u5929\u6C14\u3001\u6885\u96E8\u3001\u5730\u6C14\u6F6E\u6E7F",
      \u5730\u7406: "\u7530\u5730\u3001\u82B1\u56ED\u3001\u677E\u8F6F\u4E4B\u5730\u3001\u6E7F\u5730\u3001\u519C\u7530\u3001\u6D3C\u5730\u3001\u5893\u5730\u3001\u6CBC\u6CFD",
      \u5EFA\u7B51: "\u623F\u820D\u3001\u5730\u4E0B\u5BA4\u3001\u4F4E\u77EE\u5EFA\u7B51\u3001\u5E73\u623F\u3001\u7CAE\u4ED3\u3001\u6CE5\u571F\u5C4B\u3001\u5395\u6240",
      \u4EBA\u7269: "\u59BB\u59BE\u3001\u519C\u6C11\u3001\u9634\u8C0B\u8005\u3001\u4FDD\u59C6\u3001\u56ED\u4E01\u3001\u4E2D\u4ECB\u3001\u79C1\u4E0B\u4EA4\u6613\u8005",
      \u5F62\u6001: "\u77EE\u80D6\u3001\u9762\u9EC4\u3001\u8EAB\u6750\u4F4E\u77EE\u3001\u76AE\u80A4\u7C97\u7CD9\u3001\u9762\u76EE\u4E0D\u6E05",
      \u6027\u60C5: "\u5FC3\u601D\u7F1C\u5BC6\u3001\u4F18\u67D4\u5BE1\u65AD\u3001\u5305\u5BB9\u67D4\u987A\u3001\u5C0F\u5FC3\u8C28\u614E\u3001\u5584\u4E8E\u5BDF\u8A00\u89C2\u8272\u3001\u5584\u4E8E\u5E55\u540E\u64CD\u63A7",
      \u4EBA\u4F53: "\u813E\u3001\u8179\u90E8\u3001\u808C\u8089\u3001\u6D88\u5316\u7CFB\u7EDF\u3001\u76AE\u80A4",
      \u9759\u7269: "\u6CE5\u571F\u3001\u7EBA\u7EC7\u54C1\u3001\u751C\u98DF\u3001\u9762\u7C89\u3001\u6742\u7CAE\u3001\u5316\u5986\u54C1\u3001\u7530\u5951\u3001\u5730\u5951",
      \u989C\u8272: "\u9EC4\u8272\u3001\u8089\u8272\u3001\u571F\u9EC4\u8272",
      \u5947\u95E8\u89D2\u8272: "\u5DF1\u4E3A\u516D\u4EEA\u4E4B\u4E8C\uFF0C\u7532\u620C\u9041\u4E8E\u5DF1\u3002\u5DF1\u4E3A\u5730\u6237\u3001\u5893\u5E93\uFF0C\u4EE3\u8868\u575F\u5893\u3001\u9634\u6697\u3001\u9690\u79C1\u4E4B\u5730\u3002\u5DF1\u52A0\u4E09\u5947\u4E3A\u5893\u4E2D\u85CF\u5947",
      \u516D\u58EC\u5173\u8054: "\u5DF1\u5373\u7532\u620C\uFF0C\u620C\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u6CB3\u9B41'\u3002\u6CB3\u9B41\u4E3B\u7262\u72F1\u5211\u7F5A\u3001\u9634\u6697\u5E7D\u95ED\u3001\u575F\u5893\u5893\u5E93\u3002\u620C\u4E3A\u5929\u95E8\u534E\u76D6\u3001\u706B\u5E93\u4E4B\u4F4D\uFF0C\u4E3B\u4E89\u8BBC\u5B98\u975E\u3001\u7262\u72F1\u4E4B\u707E\u3002\u5728\u5927\u516D\u58EC\u4E2D\u6CB3\u9B41\u4E3A\u9634\u4E2D\u4E4B\u9634\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u4E8B\u6697\u6666\u4E0D\u660E\u3001\u6709\u7262\u72F1\u4E4B\u5FE7\u3002\u5728\u5947\u95E8\u4E2D\u5DF1\u7684\u6CB3\u9B41\u7279\u6027\u5F3A\u5316\u4E86\u5DF1\u4E3A\u5730\u6237\u5893\u5E93\u7684\u542B\u4E49\u2014\u2014\u6D4B\u7262\u72F1\u770B\u5DF1\u843D\u5BAB\uFF0C\u6D4B\u575F\u5893\u9634\u5B85\u4EA6\u4EE5\u5DF1\u4E3A\u53C2\u8003"
    },
    \u5E9A: {
      \u672C\u4E49: "\u5E9A\u8005\uFF0C\u66F4\u4E5F\uFF0C\u4E07\u7269\u66F4\u65B0\u4E4B\u610F\u3002\u521A\u5065\u4E4B\u91D1\u3002\u9633\u91D1\uFF0C\u4E3A\u5175\u6208\u4E3A\u5200\u5251\u3002\u4F4D\u5C45\u897F\u65B9\u3002\u4E94\u810F\u53D7\u80BA\u4E3B\u5927\u80A0\u548C\u9AA8\u9ABC\u3002\u989C\u8272\u767D\u3002\u4E94\u5473\u4E3A\u8F9B\u3002\u6027\u53EF\u77E5\u9633\u521A\u679C\u51B3\uFF0C\u6740\u4F10\u51B3\u65AD\uFF0C\u597D\u52C7\u597D\u6597\u3002\u5728\u5947\u95E8\u4E2D\u5E9A\u4E3A\u592A\u767D\u3001\u5929\u5211\uFF0C\u4EE3\u8868\u654C\u4EBA\u3001\u4EC7\u4EBA\u3001\u963B\u9694\u3001\u5C0F\u4EBA\u3001\u707E\u96BE\u3002\u5E9A\u5B57\u5F62\u5982\u521A\u786C\u7684\u79CB\u91D1\uFF0C\u4EE3\u8868\u53D8\u66F4\u3001\u8083\u6740\u3001\u5211\u7F5A\u3001\u963B\u788D\u3001\u9053\u8DEF",
      \u4E94\u884C: "\u91D1",
      \u9634\u9633: "\u9633",
      \u65B9\u4F4D: "\u897F\u65B9",
      \u661F\u5BBF: "\u592A\u767D\u91D1\u661F\u3001\u767D\u864E\u3001\u5929\u5211",
      \u6027\u683C: "\u521A\u6BC5\u679C\u65AD\u3001\u597D\u52C7\u597D\u6597\u3001\u94C1\u9762\u65E0\u60C5\u3002\u6027\u521A\u800C\u66B4\uFF0C\u6709\u6740\u4F10\u4E4B\u6C14",
      \u957F\u751F: "\u957F\u751F\u5728\u5DF3\uFF0C\u6C90\u6D74\u5728\u5348\uFF0C\u51A0\u5E26\u5728\u672A\uFF0C\u4E34\u5B98\u5728\u7533\uFF0C\u5E1D\u65FA\u5728\u9149\uFF0C\u8870\u5728\u620C\uFF0C\u75C5\u5728\u4EA5\uFF0C\u6B7B\u5728\u5B50\uFF0C\u5893\u5728\u4E11\uFF0C\u7EDD\u5728\u5BC5\uFF0C\u80CE\u5728\u536F\uFF0C\u517B\u5728\u8FB0",
      \u6982\u5FF5: "\u6218\u4E89\u3001\u5211\u7F5A\u3001\u8083\u6740\u3001\u9053\u8DEF\u3001\u963B\u9694\u3001\u7ADE\u4E89\u3001\u4EC7\u654C\u3001\u53D8\u9769\u3001\u66F4\u65B0\u3001\u521A\u786C\u3001\u6740\u6C14\u3001\u94C1\u9762\u3001\u8FC1\u79FB\u3001\u4F20\u9012",
      \u5929\u65F6: "\u79CB\u98CE\u3001\u971C\u964D\u3001\u5927\u98CE\u3001\u51B0\u96F9\u3001\u5E72\u71E5\u4E4B\u6C14\u3001\u8083\u6740\u4E4B\u79CB",
      \u5730\u7406: "\u77FF\u5C71\u3001\u94C1\u8DEF\u3001\u5173\u9698\u3001\u6218\u573A\u3001\u897F\u65B9\u3001\u91D1\u5C5E\u51B6\u70BC\u533A\u3001\u5211\u573A\u3001\u9053\u8DEF\u3001\u9A7F\u7AD9",
      \u5EFA\u7B51: "\u5175\u8425\u3001\u6CD5\u9662\u3001\u5DE5\u5382\u3001\u76D1\u72F1\u3001\u91D1\u5C5E\u5382\u3001\u94A2\u94C1\u5382\u3001\u6B66\u5668\u5E93\u3001\u8F66\u7AD9",
      \u4EBA\u7269: "\u519B\u4EBA\u3001\u8B66\u5BDF\u3001\u6CD5\u5B98\u3001\u6B66\u672F\u5BB6\u3001\u5916\u79D1\u533B\u751F\u3001\u654C\u4EBA\u3001\u4EC7\u4EBA\u3001\u7ADE\u4E89\u5BF9\u624B\u3001\u523D\u5B50\u624B\u3001\u4FE1\u4F7F\u3001\u9A7F\u5352",
      \u5F62\u6001: "\u65B9\u6B63\u6709\u529B\u3001\u9762\u767D\u3001\u4F53\u683C\u58EE\u7855\u3001\u68F1\u89D2\u5206\u660E\u3001\u76EE\u5149\u9510\u5229",
      \u6027\u60C5: "\u521A\u70C8\u679C\u51B3\u3001\u597D\u6597\u4E89\u5F3A\u3001\u94C1\u9762\u65E0\u79C1\u3001\u5AC9\u6076\u5982\u4EC7\u3001\u6740\u4F10\u679C\u65AD\u3001\u597D\u52C7\u5584\u6218\u3001\u5584\u5954\u8D70",
      \u4EBA\u4F53: "\u80BA\u3001\u5927\u80A0\u3001\u9AA8\u9ABC\u3001\u7259\u9F7F\u3001\u6C14\u7BA1\u3001\u810A\u690E\u3001\u7B4B\u9AA8",
      \u9759\u7269: "\u5200\u5251\u5175\u5668\u3001\u91D1\u5C5E\u5668\u5177\u3001\u8F9B\u8FA3\u98DF\u54C1\u3001\u6C7D\u8F66\u3001\u673A\u68B0\u3001\u94A2\u94C1\u3001\u624B\u94D0\u3001\u8F66\u8F86",
      \u989C\u8272: "\u767D\u8272\u3001\u94F6\u8272\u3001\u91D1\u5C5E\u8272",
      \u5947\u95E8\u89D2\u8272: "\u5E9A\u4E3A\u516D\u4EEA\u4E4B\u4E09\uFF0C\u7532\u7533\u9041\u4E8E\u5E9A\u3002\u5E9A\u4E3A\u592A\u767D\u5929\u5211\uFF0C\u4EE3\u8868\u654C\u4EBA\u3001\u963B\u9694\u3001\u707E\u96BE\u3002\u5947\u95E8\u4E2D\u5E9A\u662F\u6700\u5927\u7684\u51F6\u661F\u516D\u4EEA\uFF0C\u683C\u5C40\u4E2D\u9022\u5E9A\u591A\u4E3B\u4E0D\u5229\u3002\u5E9A\u52A0\u4E09\u5947\u591A\u4E3A\u51F6\u683C",
      \u516D\u58EC\u5173\u8054: "\u5E9A\u5373\u7532\u7533\uFF0C\u7533\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u4F20\u9001'\u3002\u4F20\u9001\u4E3B\u8FC1\u79FB\u53D8\u52A8\u3001\u9053\u8DEF\u4F20\u9012\u3001\u9A7F\u7AD9\u4FE1\u4F7F\u3001\u8FDC\u884C\u51FA\u5DEE\u3002\u7533\u91D1\u4E3A\u5764\u4F4D\u4E4B\u91D1\uFF0C\u957F\u751F\u4E4B\u5730\uFF0C\u65FA\u6C14\u5954\u8D70\u3002\u5728\u5927\u516D\u58EC\u4E2D\u4F20\u9001\u4E3B\u9053\u8DEF\u3001\u8FC1\u5F99\u3001\u4FE1\u606F\u4F20\u9012\u3001\u5FEB\u9012\u7269\u6D41\u3002\u5728\u5947\u95E8\u4E2D\u5E9A\u7684\u4F20\u9001\u7279\u6027\u89E3\u91CA\u4E86\u5E9A\u4E3A\u4EC0\u4E48\u65E2\u4E3B\u963B\u9694\u4E5F\u4E3B\u9053\u8DEF\u2014\u2014\u5E9A\u4E3A\u884C\u8DEF\u8005\u9047\u963B\u3001\u4E5F\u4E3A\u53D8\u66F4\u8FC1\u79FB\u4E4B\u8C61\u3002\u5E9A\u7684\u4F20\u9001\u6027\u8D28\u4F7F\u5176\u5728\u6D4B\u51FA\u884C\u65F6\u5C24\u4E3A\u91CD\u8981"
    },
    \u8F9B: {
      \u672C\u4E49: "\u8F9B\u8005\uFF0C\u65B0\u4E5F\uFF0C\u4EA6\u8F9B\u82E6\u4E4B\u610F\u3002\u4E07\u7269\u521D\u65B0\u7686\u6536\u6210\u3002\u9634\u91D1\uFF0C\u4E3A\u73E0\u5B9D\u4E3A\u9996\u9970\u3002\u4F4D\u5C45\u897F\u65B9\u3002\u4E94\u810F\u53D7\u80BA\u4E3B\u6C14\u7BA1\u548C\u9AA8\u3002\u989C\u8272\u6D45\u767D\u3002\u4E94\u5473\u4E3A\u8F9B\u3002\u6027\u53EF\u77E5\u9634\u67D4\u79C0\u7F8E\u3001\u7CBE\u81F4\u7EC6\u817B\uFF0C\u4F46\u5185\u5FC3\u82E6\u95F7\u3002\u5728\u5947\u95E8\u4E2D\u8F9B\u4E3A\u5929\u5EAD\u3001\u5929\u72F1\uFF0C\u4EE3\u8868\u9519\u8BEF\u3001\u8FC7\u5931\u3001\u7F6A\u4EBA\u3001\u5211\u7F5A\u3002\u8F9B\u5B57\u5F62\u5982\u8F9B\u82E6\u52B3\u4F5C\u4E4B\u4EBA\uFF0C\u4EA6\u5982\u65B0\u751F\u4E4B\u91D1\uFF0C\u4EE3\u8868\u8F9B\u82E6\u3001\u5211\u5177\u3001\u8FC7\u5931\u3001\u4FEE\u6B63\u3001\u7CBE\u81F4",
      \u4E94\u884C: "\u91D1",
      \u9634\u9633: "\u9634",
      \u65B9\u4F4D: "\u897F\u65B9",
      \u661F\u5BBF: "\u91D1\u661F\u3001\u7389\u8861\u661F\u3001\u5929\u5EAD",
      \u6027\u683C: "\u6E05\u79C0\u5185\u655B\u3001\u5FC3\u601D\u7EC6\u817B\u3001\u6CE8\u91CD\u5916\u8868\u3002\u5916\u8868\u5149\u9C9C\u800C\u5185\u5FC3\u8F9B\u9178",
      \u957F\u751F: "\u957F\u751F\u5728\u5B50\uFF0C\u6C90\u6D74\u5728\u4EA5\uFF0C\u51A0\u5E26\u5728\u620C\uFF0C\u4E34\u5B98\u5728\u9149\uFF0C\u5E1D\u65FA\u5728\u7533\uFF0C\u8870\u5728\u672A\uFF0C\u75C5\u5728\u5348\uFF0C\u6B7B\u5728\u5DF3\uFF0C\u5893\u5728\u8FB0\uFF0C\u7EDD\u5728\u536F\uFF0C\u80CE\u5728\u5BC5\uFF0C\u517B\u5728\u4E11",
      \u6982\u5FF5: "\u6539\u9769\u3001\u4FEE\u65B0\u3001\u7CBE\u81F4\u3001\u9519\u8BEF\u3001\u8FC7\u5931\u3001\u8F9B\u82E6\u3001\u6094\u65B0\u3001\u6E05\u65B0\u3001\u9510\u5229\u3001\u5211\u7F5A\u3001\u7F6A\u8D23\u3001\u6CD5\u5F8B\u3001\u5149\u660E\u3001\u8363\u8000",
      \u5929\u65F6: "\u971C\u3001\u9732\u3001\u96FE\u3001\u79CB\u96E8\u3001\u8584\u96FE\u3001\u5BD2\u9732\u3001\u6E05\u51B7\u3001\u70C8\u65E5\uFF08\u5348\u706B\u7279\u6027\uFF09",
      \u5730\u7406: "\u73E0\u5B9D\u5E97\u3001\u9996\u9970\u94FA\u3001\u7CBE\u7F8E\u4E4B\u5730\u3001\u7F8E\u5BB9\u9662\u3001\u94F6\u884C\u91D1\u5E93\u3001\u6CD5\u9662\u3001\u76D1\u72F1\u3001\u671D\u5802\u3001\u5BAB\u6BBF",
      \u5EFA\u7B51: "\u94F6\u884C\u3001\u73E0\u5B9D\u5E97\u3001\u9AD8\u7EA7\u4F1A\u6240\u3001\u7CBE\u54C1\u5E97\u3001\u7259\u79D1\u8BCA\u6240\u3001\u6574\u5F62\u533B\u9662\u3001\u6CD5\u5EAD",
      \u4EBA\u7269: "\u5C11\u5973\u3001\u5F8B\u5E08\u3001\u88C1\u7F1D\u3001\u96D5\u523B\u5E08\u3001\u7259\u533B\u3001\u7F8E\u5BB9\u5E08\u3001\u7F6A\u72AF\u3001\u6CD5\u5B98\u3001\u7EAA\u68C0\u4EBA\u5458\u3001\u671D\u81E3",
      \u5F62\u6001: "\u7626\u5C0F\u79C0\u6C14\u3001\u9762\u767D\u6E05\u79C0\u3001\u7CBE\u81F4\u5C0F\u5DE7\u3001\u4E94\u5B98\u7CBE\u81F4\u3001\u9762\u5982\u51A0\u7389",
      \u6027\u60C5: "\u6E05\u9AD8\u81EA\u8BE9\u3001\u7231\u7F8E\u6C42\u7CBE\u3001\u5FC3\u601D\u7EC6\u817B\u3001\u795E\u7ECF\u654F\u611F\u3001\u5AC9\u5992\u5FC3\u5F3A\u3001\u5185\u5FC3\u8F9B\u9178\u3001\u597D\u9762\u5B50\u3001\u8FFD\u6C42\u8363\u8000",
      \u4EBA\u4F53: "\u80BA\u3001\u6C14\u7BA1\u3001\u9AA8\u9ABC\u3001\u7259\u9F7F\u3001\u547C\u5438\u9053\u3001\u76AE\u80A4",
      \u9759\u7269: "\u73E0\u5B9D\u9996\u9970\u3001\u94B1\u5E01\u3001\u9488\u7EBF\u3001\u624B\u672F\u5200\u3001\u87BA\u4E1D\u3001\u9489\u5B50\u3001\u522B\u9488\u3001\u624B\u94D0\u3001\u5211\u5177\u3001\u9526\u8863\u534E\u670D",
      \u989C\u8272: "\u767D\u8272\u3001\u6D45\u7070\u8272\u3001\u94F6\u767D\u8272",
      \u5947\u95E8\u89D2\u8272: "\u8F9B\u4E3A\u516D\u4EEA\u4E4B\u56DB\uFF0C\u7532\u5348\u9041\u4E8E\u8F9B\u3002\u8F9B\u4E3A\u5929\u5EAD\u5929\u72F1\uFF0C\u4EE3\u8868\u8FC7\u5931\u3001\u6094\u6539\u3001\u5211\u7F5A\u3001\u6CD5\u5F8B\u3002\u8F9B\u6709\u6539\u8FC7\u81EA\u65B0\u4E4B\u610F\uFF0C\u9022\u4E4B\u6709\u6CD5\u5F8B\u4E8B\u52A1\u3001\u8FC7\u5931\u8D23\u4EFB\u4E4B\u8C61",
      \u516D\u58EC\u5173\u8054: "\u8F9B\u5373\u7532\u5348\uFF0C\u5348\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u80DC\u5149'\u3002\u80DC\u5149\u4E3B\u5149\u660E\u6B63\u5927\u3001\u6587\u4E66\u544A\u72B6\u3001\u5B98\u8BBC\u8BC9\u8BBC\u3001\u8003\u8BD5\u6587\u7AE0\u3002\u5348\u706B\u4E3A\u81F3\u9633\u4E4B\u4F4D\uFF0C\u4E07\u7269\u7686\u663E\u3001\u5149\u660E\u901A\u8FBE\u3002\u5728\u5927\u516D\u58EC\u4E2D\u80DC\u5149\u4E3B\u6587\u660E\u793C\u4EEA\u3001\u6D88\u606F\u4FE1\u606F\u3001\u516C\u6587\u544A\u72B6\u3002\u5728\u5947\u95E8\u4E2D\u8F9B\u7684\u80DC\u5149\u7279\u6027\u4F7F\u8F9B\u517C\u6709\u5149\u660E\u663E\u8FBE\u4E4B\u8C61\u2014\u2014\u867D\u4E3B\u8FC7\u5931\uFF0C\u4F46\u4E5F\u4EE3\u8868\u516C\u5F00\u5BA1\u5224\u3001\u6CD5\u5F8B\u88C1\u51B3\u3001\u5149\u660E\u6B63\u4E49\u3002\u8F9B\u843D\u5BAB\u6D4B\u5B98\u8BBC\u8BC9\u8BBC\u65F6\uFF0C\u80DC\u5149\u7684\u6587\u6848\u6027\u8D28\u5C24\u5176\u91CD\u8981"
    },
    \u58EC: {
      \u672C\u4E49: "\u58EC\u8005\uFF0C\u4EFB\u4E5F\uFF0C\u9633\u6C14\u4EFB\u517B\u4E07\u7269\u4E8E\u4E0B\u4E5F\u3002\u9633\u6C34\uFF0C\u4E3A\u5927\u6D77\u4E3A\u5927\u6CB3\u3002\u4F4D\u5C45\u5317\u65B9\u3002\u4E94\u810F\u53D7\u8180\u80F1\u4E3B\u8840\u6DB2\u548C\u80EB\u9AA8\u3002\u989C\u8272\u6DF1\u9ED1\u3002\u4E94\u5473\u4E3A\u54B8\u3002\u6027\u53EF\u77E5\u9633\u667A\u6167\u5954\u653E\u3001\u8DB3\u667A\u591A\u8C0B\u4F46\u72E1\u8BC8\u5584\u53D8\u3002\u5728\u5947\u95E8\u4E2D\u58EC\u4E3A\u5929\u7262\uFF0C\u4EE3\u8868\u6D41\u52A8\u3001\u5978\u90AA\u3001\u8BE1\u8BA1\u3002\u58EC\u5B57\u5F62\u5982\u4EBA\u6000\u598A\uFF0C\u4EA6\u5982\u6CE2\u6D9B\u6C79\u6D8C\uFF0C\u4EE3\u8868\u4EFB\u6027\u3001\u5954\u653E\u3001\u598A\u5B55\u3001\u6D69\u8361\u3001\u667A\u8C0B",
      \u4E94\u884C: "\u6C34",
      \u9634\u9633: "\u9633",
      \u65B9\u4F4D: "\u5317\u65B9",
      \u661F\u5BBF: "\u6C34\u661F\u3001\u5929\u6CB3\u661F\u3001\u5317\u6781\u661F\u3001\u5929\u7262",
      \u6027\u683C: "\u667A\u6167\u806A\u9896\u3001\u8DB3\u667A\u591A\u8C0B\u4F46\u72E1\u733E\u5584\u53D8\u3002\u5584\u4E8E\u8C0B\u7565\u3001\u4E0D\u62D8\u5C0F\u8282\u3001\u653E\u8361\u4E0D\u7F81",
      \u957F\u751F: "\u957F\u751F\u5728\u7533\uFF0C\u6C90\u6D74\u5728\u9149\uFF0C\u51A0\u5E26\u5728\u620C\uFF0C\u4E34\u5B98\u5728\u4EA5\uFF0C\u5E1D\u65FA\u5728\u5B50\uFF0C\u8870\u5728\u4E11\uFF0C\u75C5\u5728\u5BC5\uFF0C\u6B7B\u5728\u536F\uFF0C\u5893\u5728\u8FB0\uFF0C\u7EDD\u5728\u5DF3\uFF0C\u80CE\u5728\u5348\uFF0C\u517B\u5728\u672A",
      \u6982\u5FF5: "\u667A\u6167\u3001\u6D41\u901A\u3001\u53D8\u52A8\u3001\u5954\u6CE2\u3001\u6D69\u5927\u3001\u6D2A\u6D9D\u3001\u822A\u884C\u3001\u8D38\u6613\u3001\u4EFB\u6027\u3001\u5978\u8BC8\u3001\u5929\u7262\u3001\u598A\u5B55\u3001\u89D2\u6597\u3001\u521A\u731B",
      \u5929\u65F6: "\u5927\u96E8\u3001\u66B4\u98CE\u96E8\u3001\u6D2A\u6C34\u3001\u53F0\u98CE\u3001\u6D77\u5578\u3001\u66B4\u96EA\u3001\u5927\u6F6E\u3001\u9F99\u5377\u98CE",
      \u5730\u7406: "\u6C5F\u6CB3\u6E56\u6D77\u3001\u6E2F\u53E3\u3001\u7801\u5934\u3001\u6C34\u7535\u7AD9\u3001\u5927\u575D\u3001\u8FDC\u6D0B\u3001\u5317\u65B9\u3001\u6218\u573A",
      \u5EFA\u7B51: "\u6C34\u5229\u8BBE\u65BD\u3001\u7801\u5934\u3001\u6D74\u573A\u3001\u6E38\u6CF3\u9986\u3001\u6C34\u5854\u3001\u5927\u575D\u3001\u8239\u575E\u3001\u76D1\u72F1",
      \u4EBA\u7269: "\u667A\u8005\u3001\u5546\u65C5\u3001\u6D41\u6D6A\u8005\u3001\u76D7\u8D3C\u3001\u8239\u5458\u3001\u6C34\u624B\u3001\u5192\u9669\u5BB6\u3001\u9A97\u5B50\u3001\u6295\u673A\u8005\u3001\u89D2\u6597\u58EB\u3001\u8BBC\u5E08",
      \u5F62\u6001: "\u9762\u9ED1\u80A5\u80D6\u3001\u4F53\u6001\u4E30\u6EE1\u3001\u6B65\u5C65\u98D8\u5FFD\u3001\u58F0\u97F3\u6D2A\u4EAE\u3001\u6C14\u52BF\u903C\u4EBA",
      \u6027\u60C5: "\u806A\u660E\u72E1\u733E\u3001\u597D\u52A8\u5584\u53D8\u3001\u5192\u9669\u7CBE\u795E\u3001\u6562\u60F3\u6562\u505A\u3001\u5954\u6CE2\u52B3\u788C\u3001\u4EFB\u6027\u653E\u7EB5\u3001\u521A\u731B\u597D\u6597",
      \u4EBA\u4F53: "\u80BE\u3001\u8180\u80F1\u3001\u8840\u6DB2\u3001\u751F\u6B96\u7CFB\u7EDF\u3001\u5185\u5206\u6CCC\u3001\u80EB\u9AA8\u3001\u5C0F\u817F",
      \u9759\u7269: "\u6C34\u4EA7\u54C1\u3001\u54B8\u5473\u98DF\u54C1\u3001\u58A8\u6C41\u3001\u6CB9\u7C7B\u3001\u6DB2\u4F53\u3001\u821F\u8239\u3001\u5927\u578B\u6C34\u5668\u3001\u9C7C\u7F51\u3001\u76D1\u72F1\u67B7\u9501",
      \u989C\u8272: "\u9ED1\u8272\u3001\u6DF1\u84DD\u8272",
      \u5947\u95E8\u89D2\u8272: "\u58EC\u4E3A\u516D\u4EEA\u4E4B\u4E94\uFF0C\u7532\u8FB0\u9041\u4E8E\u58EC\u3002\u58EC\u4E3A\u5929\u7262\uFF0C\u4EE3\u8868\u7262\u7B3C\u56F0\u9501\u3001\u5978\u90AA\u8BE1\u8BA1\u3002\u58EC\u6027\u5584\u53D8\u591A\u7AEF\u3001\u4E3B\u5978\u8BC8\u6D41\u52A8\u3002\u9022\u4E4B\u9632\u88AB\u56F0\u3001\u88AB\u9A97",
      \u516D\u58EC\u5173\u8054: "\u58EC\u5373\u7532\u8FB0\uFF0C\u8FB0\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u5929\u7F61'\u3002\u5929\u7F61\u4E3B\u5211\u72F1\u6218\u6597\u3001\u6597\u8BBC\u4E89\u7ADE\u3001\u521A\u731B\u5F3A\u608D\u3001\u7834\u574F\u529B\u6781\u5F3A\u3002\u8FB0\u4E3A\u6C34\u5E93\u4E4B\u4F4D\u3001\u9F99\u4E4B\u672C\u6C14\uFF0C\u5929\u7F61\u5982\u5929\u4E0A\u7684\u5317\u6597\u4E03\u661F\u4E4B\u7F61\u6C14\u3002\u5728\u5927\u516D\u58EC\u4E2D\u5929\u7F61\u4E3B\u6218\u6597\u731B\u70C8\u3001\u6B63\u9762\u51B2\u7A81\u3001\u68F1\u89D2\u5CE5\u5D58\uFF0C\u53C8\u4E3B\u533B\u5DEB\u535C\u7B6E\u3002\u5728\u5947\u95E8\u4E2D\u58EC\u7684\u5929\u7F61\u7279\u6027\u4F7F\u58EC\u517C\u6709\u521A\u731B\u6218\u6597\u4E4B\u8C61\u2014\u2014\u58EC\u4E0D\u4EC5\u4E3B\u5978\u8BC8\uFF0C\u66F4\u4E3B\u6B63\u9762\u51B2\u7A81\u548C\u66B4\u529B\u5BF9\u6297\u3002\u5929\u7F61\u4E34\u8FB0\u53C8\u4E3A\u5929\u7262\u4E4B\u5730\uFF0C\u53CC\u91CD\u7262\u72F1\u4E4B\u8C61\u66F4\u52A0\u51F6\u9669"
    },
    \u7678: {
      \u672C\u4E49: "\u7678\u8005\uFF0C\u5373\u63C6\uFF0C\u4E07\u7269\u95ED\u85CF\uFF0C\u6000\u598A\u5730\u4E0B\uFF0C\u63C6\u7136\u840C\u82BD\u3002\u4E94\u884C\u5C5E\u6C34\uFF0C\u4E3A\u9634\u6C34\uFF0C\u4E3A\u5929\u85CF\uFF0C\u4E3A\u7384\u6B66\u3002\u4F4D\u5C45\u5317\u65B9\u3002\u4E94\u810F\u53D7\u80BE\u4E3B\u80CC\u548C\u5FC3\u5305\uFF0C\u4F53\u8868\u4E3B\u8DB3\u3002\u989C\u8272\u6D45\u9ED1\u3002\u6027\u53EF\u77E5\u9633\u67D4\u672A\u6D9E\uFF0C\u6027\u60C5\u61A8\u76F4\uFF0C\u4E0D\u77E5\u66B4\u6012\u3002\u5931\u4EE4\u5219\u8BE1\u5219\u6DEB\u4EB5\u6C89\u5927\uFF0C\u6216\u63E3\u6469\u5C3E\u5DF4\u3002\u5728\u5947\u95E8\u4E2D\u7678\u4E3A\u5929\u7F51\u3001\u534E\u76D6\uFF0C\u4E3B\u5173\u9690\u4E8B\u5BC6\u3001\u7F51\u7F57\u56F0\u9501",
      \u4E94\u884C: "\u6C34",
      \u9634\u9633: "\u9634",
      \u65B9\u4F4D: "\u5317\u65B9",
      \u661F\u5BBF: "\u6C34\u661F\u3001\u7384\u6B66\u661F\u3001\u6D77\u738B\u661F\u3001\u5929\u7F51",
      \u6027\u683C: "\u9634\u67D4\u5185\u655B\uFF0C\u6DF1\u6C89\u591A\u601D\uFF0C\u611F\u60C5\u4E30\u5BCC\u3002\u6027\u61A8\u76F4\uFF0C\u4E0D\u77E5\u66B4\u6012\u3002\u4E0E\u6027\u751F\u6D3B\u6709\u5173\u7CFB\u7684\u4E8B\u7269\u6216\u4EBA",
      \u957F\u751F: "\u957F\u751F\u5728\u536F\uFF0C\u5E1D\u65FA\u5728\u4EA5\uFF0C\u6B7B\u5728\u7533\uFF0C\u5893\u5728\u672A\uFF0C\u7EDD\u5728\u5348",
      \u6982\u5FF5: "\u8270\u96BE\u56F0\u82E6\u3001\u96E8\u3001\u6D41\u5F0F\u3001\u53D8\u52A8\u3001\u529F\u540D\u3001\u5B98\u540F\u3001\u8349\u521B\u3001\u5EFA\u6811",
      \u5929\u65F6: "\u7F57\u5E10\u3001\u9ED1\u6D1E\u3001\u65E5\u8680\u3001\u6DF1\u591C\u3001\u51AC\u5929\u3001\u6625\u96E8\u3001\u51DD\u51B0\u3001\u6D77\u738B\u661F\u7B49",
      \u5730\u7406: "\u6D77\u6D0B\u3001\u6D77\u5C9B\u3001\u805A\u6C34\u5904\u3001\u5730\u6CBC\u3001\u98CE\u6C34\u7684\u6765\u9F99\u7B49",
      \u5EFA\u7B51: "\u6C34\u5854\u3001\u5730\u4E95\u3001\u5730\u4E0B\u6C34\u3001\u6C61\u6C34\u5904\u7406\u573A\u3001\u6C34\u6C60\u3001\u6D74\u7F38\u3001\u5730\u4E0B\u5BA4\u3001\u540E\u95E8\u540E\u8DEF\u7B49",
      \u4EBA\u7269: "\u535A\u58EB\u3001\u9690\u58EB\u3001\u5FC3\u7406\u5B66\u5BB6\u3001\u6F5C\u6C34\u5458\u3001\u4FA6\u63A2\u3001\u95F4\u8C0B\u3001\u5C0F\u513F\u3001\u4E5E\u4E10\u3001\u529F\u66F9\u5B98\u540F\u3001\u8349\u521B\u8005",
      \u5F62\u6001: "\u77EE\u5C0F\u3001\u9762\u9ED1\u3001\u9634\u67D4",
      \u6027\u60C5: "\u61A8\u76F4\u3001\u591A\u8651\u3001\u5FF5\u65E7\u3001\u654F\u611F\u3001\u6C89\u9ED8\u3001\u80C6\u5C0F\u6015\u4E8B\u3001\u591A\u6148\u5584\u610F\u3001\u6F5C\u529B\u4E30\u5BCC\u7B49",
      \u4EBA\u4F53: "\u8DB3\u3001\u9AA8\u9AD3\u3001\u9759\u8109\u3001\u80BE\u810F\u3001\u5185\u5206\u6CCC\u7CFB\u7EDF\u3001\u5E73\u8861\u7CFB\u7EDF\u3001\u553E\u6DB2\u3001\u7CBE\u6DB2\u3001\u75E3\u3001\u53E3\u6C34\u3001\u773C\u6CEA\u3001\u9F3B\u6D95\u3001\u6C57\u6DB2\u3001\u5C3F\u6DB2\u7B49",
      \u9759\u7269: "\u6DE1\u5473\u98DF\u54C1\u3001\u9171\u7C7B\u3001\u9152\u3001\u76D0\u3001\u8336\u3001\u996E\u54C1\u3001\u6CB9\u6F06\u3001\u6DB2\u4F53\u7269\u54C1\u3001\u6C34\u5177\u3001\u7B14\u58A8\u3001\u68FA\u6750\u3001\u6E05\u6D01\u5242\u7B49",
      \u989C\u8272: "\u6DE1\u9ED1\u8272\u3001\u7384\u8272\u3001\u7070\u3001\u84DD",
      \u5947\u95E8\u89D2\u8272: "\u7678\u4E3A\u516D\u4EEA\u4E4B\u516D\uFF0C\u7532\u5BC5\u9041\u4E8E\u7678\u3002\u7678\u4E3A\u5929\u7F51\u534E\u76D6\uFF0C\u4EE3\u8868\u7F51\u7F57\u7B3C\u7F69\u3001\u5929\u7F57\u5730\u7F51\u3002\u7678\u4E3B\u9690\u79D8\u56F0\u987F\u3001\u6697\u4E2D\u53D7\u5236\u3002\u9022\u4E4B\u4E8B\u6709\u963B\u788D\u3001\u6697\u4E2D\u53D7\u56F0",
      \u516D\u58EC\u5173\u8054: "\u7678\u5373\u7532\u5BC5\uFF0C\u5BC5\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u529F\u66F9'\u3002\u529F\u66F9\u4E3B\u5B98\u540F\u529F\u540D\u3001\u5EFA\u529F\u7ACB\u4E1A\u3001\u5B98\u5E9C\u6587\u6848\u3001\u8349\u521B\u5F00\u7AEF\u3002\u5BC5\u6728\u4E3A\u4E09\u9633\u4E4B\u4F4D\u3001\u751F\u6C14\u4E4B\u9996\uFF0C\u529F\u66F9\u5982\u65B0\u5E74\u521D\u59CB\u4E07\u7269\u840C\u53D1\u4E4B\u529B\u91CF\u3002\u5728\u5927\u516D\u58EC\u4E2D\u529F\u66F9\u4E3B\u4ED5\u9014\u5347\u8FC1\u3001\u529F\u540D\u5229\u7984\u3001\u89C4\u5212\u7B79\u5EFA\u3002\u5728\u5947\u95E8\u4E2D\u7678\u7684\u529F\u66F9\u7279\u6027\u4E3A\u7678\u589E\u6DFB\u4E86\u8349\u521B\u5EFA\u529F\u4E4B\u8C61\u2014\u2014\u7678\u867D\u4E3B\u5929\u7F51\u56F0\u987F\uFF0C\u4F46\u7532\u5BC5\u529F\u66F9\u7684\u529B\u91CF\u6697\u793A\u7740'\u56F0\u5883\u4E2D\u5B55\u80B2\u65B0\u673A'\u3001'\u7EDD\u5904\u9022\u751F'\u3002\u7678\u65EC\u9996\u4E3A\u7532\u5BC5\uFF0C\u5BC5\u4EA6\u4E3A\u7532\u6728\u957F\u751F\u4E4B\u5730\uFF0C\u6545\u7678\u4E2D\u6697\u85CF\u751F\u673A\u4E0E\u529F\u540D"
    }
  };

  // src/data/zhi_fu_ke_ying.json
  var zhi_fu_ke_ying_default = {
    \u5929\u84EC: {
      \u5B50: "\u4E3B\u9634\u4EBA\u6697\u5BB3\uFF0C\u6C34\u4E0A\u751F\u707E\u3002",
      \u4E11: "\u4E3B\u7530\u571F\u4E4B\u4E89\uFF0C\u9634\u79C1\u6697\u6627\u3002",
      \u5BC5: "\u4E3B\u76D7\u8D3C\u4FB5\u72AF\uFF0C\u591C\u95F4\u63D0\u9632\u3002",
      \u536F: "\u4E3B\u6709\u53E3\u820C\u662F\u975E\uFF0C\u6697\u4E2D\u7834\u8017\u3002",
      \u8FB0: "\u4E3B\u6C34\u60A3\uFF0C\u9634\u4EBA\u4F5C\u795F\u3002",
      \u5DF3: "\u4E3B\u5B98\u975E\u8BBC\u72F1\uFF0C\u9632\u706B\u707E\u3002",
      \u5348: "\u4E3B\u8840\u5149\u4E4B\u707E\uFF0C\u5357\u65B9\u4E0D\u5229\u3002",
      \u672A: "\u4E3B\u7530\u5B85\u4E0D\u5B89\uFF0C\u9634\u4EBA\u53CD\u590D\u3002",
      \u7533: "\u4E3B\u884C\u8DEF\u9047\u76D7\uFF0C\u51FA\u884C\u4E0D\u5229\u3002",
      \u9149: "\u4E3B\u9634\u79C1\u4E8B\u8D25\u9732\uFF0C\u53E3\u820C\u4E89\u7AEF\u3002",
      \u620C: "\u4E3B\u9634\u8C0B\u8D25\u9732\uFF0C\u7262\u72F1\u4E4B\u707E\u3002",
      \u4EA5: "\u4E3B\u6697\u4E2D\u6709\u8D35\u4EBA\u52A9\uFF0C\u5B9C\u9759\u5B88\u3002"
    },
    \u5929\u82AE: {
      \u5B50: "\u4E3B\u75BE\u75C5\u7F20\u8EAB\uFF0C\u9634\u4EBA\u6709\u707E\u3002",
      \u4E11: "\u4E3B\u7530\u5B85\u6709\u635F\uFF0C\u9634\u6697\u4E4B\u4E8B\u3002",
      \u5BC5: "\u4E3B\u76D7\u8D3C\u3001\u75BE\u75C5\u76F8\u4FB5\u3002",
      \u536F: "\u4E3B\u6728\u571F\u76F8\u4E89\uFF0C\u75BE\u75C5\u5728\u4E1C\u65B9\u3002",
      \u8FB0: "\u4E3B\u6E7F\u6C14\u751F\u75C5\uFF0C\u571F\u5730\u7EA0\u7EB7\u3002",
      \u5DF3: "\u4E3B\u706B\u90AA\u5165\u4FB5\uFF0C\u53E3\u820C\u751F\u75AE\u3002",
      \u5348: "\u4E3B\u5FC3\u706B\u65FA\u76DB\uFF0C\u6025\u75C7\u3002",
      \u672A: "\u4E3B\u53E4\u5893\u68FA\u6901\u4E4B\u4E8B\uFF0C\u75BE\u75C5\u5728\u813E\u80C3\u3002",
      \u7533: "\u4E3B\u5200\u4F24\u6216\u91D1\u77F3\u4E4B\u707E\u3002",
      \u9149: "\u4E3B\u80BA\u75BE\uFF0C\u91D1\u77F3\u4F24\u5BB3\u3002",
      \u620C: "\u4E3B\u65E7\u75C5\u590D\u53D1\uFF0C\u575F\u5893\u4E4B\u4E8B\u3002",
      \u4EA5: "\u4E3B\u6C34\u90AA\u5165\u4F53\uFF0C\u80BE\u75BE\u3002"
    },
    \u5929\u51B2: {
      \u5B50: "\u4E3B\u5317\u65B9\u6709\u52A8\uFF0C\u591C\u95F4\u63D0\u9632\u3002",
      \u4E11: "\u4E3B\u52A8\u800C\u6709\u963B\uFF0C\u4E0D\u5B9C\u5984\u52A8\u3002",
      \u5BC5: "\u4E3B\u51FA\u884C\u5927\u5229\uFF0C\u8FDB\u53D1\u6709\u529F\u3002",
      \u536F: "\u4E3B\u884C\u52A8\u9042\u610F\uFF0C\u5B9C\u51FA\u51FB\u3002",
      \u8FB0: "\u4E3B\u6709\u8D35\u4EBA\u6276\u6301\uFF0C\u51FA\u884C\u9047\u96E8\u3002",
      \u5DF3: "\u4E3B\u6587\u4E66\u6709\u52A8\uFF0C\u4FE1\u606F\u4F20\u6765\u3002",
      \u5348: "\u4E3B\u5357\u65B9\u6709\u5927\u4E8B\u53D1\u751F\u3002",
      \u672A: "\u4E3B\u7530\u5B85\u53D8\u52A8\uFF0C\u4E3B\u4EBA\u4E0D\u5B89\u3002",
      \u7533: "\u4E3B\u884C\u519B\u4EA4\u6218\uFF0C\u5B9C\u901F\u4E0D\u5B9C\u7F13\u3002",
      \u9149: "\u4E3B\u653B\u4F10\u6709\u529F\uFF0C\u4F46\u9632\u53E3\u820C\u3002",
      \u620C: "\u4E3B\u5175\u6208\u4E4B\u4E8B\uFF0C\u5B9C\u5B88\u4E0D\u5B9C\u653B\u3002",
      \u4EA5: "\u4E3B\u6697\u4E2D\u884C\u52A8\u6709\u5229\u3002"
    },
    \u5929\u8F85: {
      \u5B50: "\u4E3B\u667A\u6167\u806A\u660E\u4E4B\u4E8B\uFF0C\u6587\u4E66\u6709\u5229\u3002",
      \u4E11: "\u4E3B\u6587\u4E66\u8FDF\u6EDE\uFF0C\u987B\u7B49\u5F85\u65F6\u673A\u3002",
      \u5BC5: "\u4E3B\u51FA\u884C\u6709\u5229\uFF0C\u5B66\u4E1A\u6709\u6210\u3002",
      \u536F: "\u4E3B\u6587\u7AE0\u663E\u8FBE\uFF0C\u8003\u8BD5\u987A\u5229\u3002",
      \u8FB0: "\u4E3B\u5F97\u8D35\u4EBA\u6307\u70B9\u3002",
      \u5DF3: "\u4E3B\u6587\u4E66\u559C\u4FE1\uFF0C\u5229\u4E8E\u6C42\u5B66\u3002",
      \u5348: "\u4E3B\u6587\u8FD0\u4EA8\u901A\uFF0C\u5927\u5229\u79D1\u7532\u3002",
      \u672A: "\u4E3B\u6587\u4E66\u6709\u963B\uFF0C\u987B\u9632\u5C0F\u4EBA\u3002",
      \u7533: "\u4E3B\u4EA4\u901A\u4FE1\u606F\uFF0C\u51FA\u884C\u987A\u5229\u3002",
      \u9149: "\u4E3B\u53E3\u624D\u51FA\u4F17\uFF0C\u5B9C\u6F14\u8BF4\u3002",
      \u620C: "\u4E3B\u6587\u4E66\u5165\u5E93\uFF0C\u6682\u65F6\u4E0D\u5229\u3002",
      \u4EA5: "\u4E3B\u591C\u95F4\u8BFB\u4E66\u6709\u6210\u3002"
    },
    \u5929\u79BD: {
      \u5B50: "\u4E3B\u4E2D\u592E\u6709\u53D8\uFF0C\u987B\u9632\u6C34\u60A3\u3002",
      \u4E11: "\u4E3B\u7530\u571F\u4E2D\u592E\u4E4B\u4E8B\u3002",
      \u5BC5: "\u4E3B\u51FA\u884C\u534A\u9014\u6709\u53D8\u3002",
      \u536F: "\u4E3B\u4E1C\u65B9\u6709\u4E8B\u7275\u8FDE\u4E2D\u5BAB\u3002",
      \u8FB0: "\u4E3B\u571F\u5730\u57CE\u6C60\u4E4B\u4E8B\u3002",
      \u5DF3: "\u4E3B\u4E2D\u67A2\u8F6C\u53D8\uFF0C\u4E8B\u6709\u8F6C\u673A\u3002",
      \u5348: "\u4E3B\u4E2D\u5FC3\u6709\u706B\u707E\u6216\u8840\u5149\u3002",
      \u672A: "\u4E3B\u575F\u5893\u7956\u4E1A\u4E4B\u4E8B\u3002",
      \u7533: "\u4E3B\u51FA\u884C\u6709\u8F6C\u6298\u3002",
      \u9149: "\u4E3B\u4E2D\u67A2\u6709\u91D1\u77F3\u4E4B\u53D8\u3002",
      \u620C: "\u4E3B\u4E2D\u5BAB\u4F0F\u541F\uFF0C\u5B88\u65E7\u5B89\u7136\u3002",
      \u4EA5: "\u4E3B\u4E2D\u67A2\u6697\u6D41\u6D8C\u52A8\u3002"
    },
    \u5929\u5FC3: {
      \u5B50: "\u4E3B\u591C\u95F4\u6709\u8D35\u4EBA\u964D\u4E34\u3002",
      \u4E11: "\u4E3B\u836F\u94FA\u533B\u9986\u6709\u5409\u3002",
      \u5BC5: "\u4E3B\u9886\u5BFC\u53D1\u53F7\u65BD\u4EE4\uFF0C\u5B9C\u51FA\u884C\u3002",
      \u536F: "\u4E3B\u4EA4\u6D89\u8C08\u5224\u6709\u6210\u3002",
      \u8FB0: "\u4E3B\u6709\u6539\u9769\u53D8\u5316\u4E4B\u4E8B\u3002",
      \u5DF3: "\u4E3B\u6587\u6B66\u53CC\u5168\u4E4B\u4E8B\u3002",
      \u5348: "\u4E3B\u5149\u660E\u6B63\u5927\u884C\u4E8B\u3002",
      \u672A: "\u4E3B\u4E8B\u6709\u5EF6\u8FDF\uFF0C\u987B\u8010\u5FC3\u7B49\u5019\u3002",
      \u7533: "\u4E3B\u519B\u4E8B\u884C\u52A8\uFF0C\u8083\u6740\u4E4B\u6C14\u3002",
      \u9149: "\u4E3B\u91D1\u77F3\u5668\u7269\u6709\u53D8\u3002",
      \u620C: "\u4E3B\u6539\u9769\u4E4B\u4E8B\u53D7\u963B\u3002",
      \u4EA5: "\u4E3B\u591C\u95F4\u884C\u4E8B\u6709\u5229\u3002"
    },
    \u5929\u67F1: {
      \u5B50: "\u4E3B\u53E3\u820C\u662F\u975E\uFF0C\u9634\u4EBA\u642C\u5F04\u3002",
      \u4E11: "\u4E3B\u6BC1\u574F\u8D25\u574F\u4E4B\u4E8B\u3002",
      \u5BC5: "\u4E3B\u4E89\u8BBC\u51FA\u884C\uFF0C\u4E0D\u5229\u3002",
      \u536F: "\u4E3B\u6BC1\u6298\u635F\u574F\uFF0C\u5C0F\u4EBA\u5F53\u9053\u3002",
      \u8FB0: "\u4E3B\u53E3\u820C\u7EB7\u4E89\u4E0D\u65AD\u3002",
      \u5DF3: "\u4E3B\u662F\u975E\u53E3\u820C\uFF0C\u9632\u706B\u707E\u3002",
      \u5348: "\u4E3B\u5357\u65B9\u6709\u4E89\u7AEF\u3002",
      \u672A: "\u4E3B\u7530\u5B85\u6BC1\u574F\uFF0C\u53E3\u89D2\u4E89\u7AEF\u3002",
      \u7533: "\u4E3B\u5200\u5175\u4E89\u6597\u3002",
      \u9149: "\u4E3B\u91D1\u5C5E\u5668\u7269\u635F\u574F\uFF0C\u53E3\u89D2\u3002",
      \u620C: "\u4E3B\u76D1\u7262\u4E4B\u4E8B\uFF0C\u9632\u72AC\u4F24\u3002",
      \u4EA5: "\u4E3B\u6697\u4E2D\u6709\u4EBA\u7B97\u8BA1\u3002"
    },
    \u5929\u4EFB: {
      \u5B50: "\u4E3B\u4EC1\u6148\u4E4B\u4EBA\u6697\u52A9\u3002",
      \u4E11: "\u4E3B\u7530\u4EA7\u571F\u5730\u6709\u589E\u3002",
      \u5BC5: "\u4E3B\u51FA\u884C\u9047\u8D35\u4EBA\u3002",
      \u536F: "\u4E3B\u4EC1\u653F\u65BD\u60E0\uFF0C\u597D\u4E8B\u5C06\u8FD1\u3002",
      \u8FB0: "\u4E3B\u571F\u5730\u57CE\u5EFA\u6709\u5229\u3002",
      \u5DF3: "\u4E3B\u5584\u4E3E\u6709\u6210\uFF0C\u4E50\u5584\u597D\u65BD\u3002",
      \u5348: "\u4E3B\u5149\u660E\u5584\u4E8B\uFF0C\u79EF\u5FB7\u884C\u5584\u3002",
      \u672A: "\u4E3B\u7530\u5B85\u589E\u76CA\uFF0C\u7A33\u56FA\u6839\u57FA\u3002",
      \u7533: "\u4E3B\u51FA\u884C\u6709\u52A9\uFF0C\u8DEF\u9047\u5584\u4EBA\u3002",
      \u9149: "\u4E3B\u548C\u5584\u89E3\u51B3\u7EB7\u4E89\u3002",
      \u620C: "\u4E3B\u7A33\u56FA\u5B88\u6210\uFF0C\u5893\u5730\u5409\u5229\u3002",
      \u4EA5: "\u4E3B\u6697\u4E2D\u751F\u8D22\uFF0C\u6C34\u5229\u6709\u529F\u3002"
    },
    \u5929\u82F1: {
      \u5B50: "\u4E3B\u6587\u4E66\u5931\u843D\uFF0C\u6C34\u706B\u76F8\u514B\u3002",
      \u4E11: "\u4E3B\u706B\u70DB\u4E4B\u707E\u3002",
      \u5BC5: "\u4E3B\u96F7\u706B\u5E76\u884C\uFF0C\u6025\u4E8B\u6025\u529E\u3002",
      \u536F: "\u4E3B\u706B\u707E\u3001\u7535\u5668\u635F\u574F\u3002",
      \u8FB0: "\u4E3B\u96F7\u7535\u4EA4\u52A0\u3002",
      \u5DF3: "\u4E3B\u706B\u707E\u3001\u8840\u5149\u3002",
      \u5348: "\u4E3B\u5927\u706B\u707E\uFF0C\u51F6\u9669\u81F3\u6781\u3002",
      \u672A: "\u4E3B\u706B\u70E7\u7530\u5B85\u3002",
      \u7533: "\u4E3B\u519B\u706B\u4E4B\u4E8B\u3002",
      \u9149: "\u4E3B\u51B6\u70BC\u4E4B\u4E8B\u3002",
      \u620C: "\u4E3B\u706B\u5165\u575F\u5893\uFF0C\u5BB6\u5B85\u4E0D\u5B89\u3002",
      \u4EA5: "\u4E3B\u6C34\u706B\u4E0D\u6D4E\u3002"
    }
  };

  // src/data/jiu_xing.json
  var jiu_xing_default = {
    \u5929\u84EC: {
      \u4E94\u884C: "\u6C34",
      \u65B9\u4F4D: "\u5317",
      \u5366\u5BAB: "\u574E\u4E00\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u661F\u6027: "\u5929\u84EC\u661F\u53C8\u540D\u8D2A\u72FC\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u5317\u65B9\u574E\u4E00\u5BAB\uFF0C\u4E94\u884C\u5C5E\u6C34\u3002\u65FA\u4E8E\u51AC\u5B63\uFF0C\u76F8\u4E8E\u79CB\u5B63\uFF0C\u4F11\u4E8E\u6625\u5B63\uFF0C\u56DA\u4E8E\u590F\u5B63\uFF0C\u6B7B\u4E8E\u56DB\u5B63\u672B\u3002\u56E0\u6C34\u4E3B\u667A\u8C0B\u800C\u574E\u4E3B\u9669\u9677\uFF0C\u5929\u84EC\u5584\u4E8E\u6697\u4E2D\u8C0B\u5212\u4F46\u624B\u6BB5\u9634\u9669\u3002\u5929\u84EC\u5BF9\u5E94\u4F11\u95E8\uFF0C\u4E3A\u51F6\u661F\u4E4B\u9996\u3002\u5728\u53E4\u4EE3\u519B\u4E8B\u5947\u95E8\u4E2D\u5929\u84EC\u4E3B\u654C\u519B\u5927\u5C06\uFF0C\u6D4B\u76D7\u8D3C\u4EE5\u5929\u84EC\u4E3A\u7528\u795E",
      \u5409\u51F6: "\u5927\u51F6\u4E4B\u661F\u3002\u4E3B\u76D7\u8D3C\u52AB\u532A\u3001\u9634\u8C0B\u6697\u5BB3\u3002\u5B9C\u9632\u5C0F\u4EBA\u6697\u7B97\u3002\u4F46\u5229\u4E8E\u667A\u8C0B\u7B56\u5212\u3001\u4FA6\u67E5\u6697\u8BBF\u3001\u60C5\u62A5\u5DE5\u4F5C\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u667A\u8C0B\u3001\u6B3A\u9A97\u3001\u76D7\u7A83\u3001\u6697\u7B97\u3001\u9634\u9669\u3001\u79C1\u5954\u3001\u8D70\u79C1\u3001\u5077\u7A83\u3001\u8D2A\u6C61\u3001\u9690\u85CF\u3001\u8C0B\u7565\u3001\u57CE\u5E9C\u3001\u8D4C\u535A\u3001\u8BE1\u8BA1",
        \u5929\u65F6: "\u66B4\u96E8\u3001\u6D2A\u6C34\u3001\u98CE\u96EA\u3001\u66B4\u98CE\u96E8\u3001\u51B0\u96F9\u3001\u4E25\u5BD2\u3001\u591C\u96E8\u3001\u5927\u96FE",
        \u5730\u7406: "\u6C5F\u6CB3\u6E56\u6D77\u3001\u6C34\u5858\u3001\u4E0B\u6C34\u9053\u3001\u76D1\u72F1\u3001\u8D4C\u573A\u3001\u9ED1\u5E02\u3001\u5730\u4E0B\u573A\u6240\u3001\u6697\u6C9F\u3001\u6CBC\u6CFD\u3001\u5A31\u4E50\u573A\u6240",
        \u4EBA\u7269: "\u5F3A\u76D7\u3001\u5C0F\u5077\u3001\u95F4\u8C0D\u3001\u6E14\u6C11\u3001\u8239\u5DE5\u3001\u9152\u9B3C\u3001\u8D4C\u5F92\u3001\u6D41\u6C13\u3001\u6697\u63A2\u3001\u4FA6\u63A2\u3001\u6F5C\u6C34\u5458\u3001\u60C5\u62A5\u5458",
        \u6027\u60C5: "\u667A\u8C0B\u591A\u7AEF\u3001\u80C6\u5927\u5FC3\u7EC6\u3001\u559C\u6697\u4E0D\u559C\u660E\u3001\u72E1\u733E\u591A\u53D8\u3001\u8D2A\u5A6A\u3001\u9634\u9669\u3001\u57CE\u5E9C\u6781\u6DF1\u3001\u5584\u4E8E\u4F2A\u88C5",
        \u5F62\u6001: "\u9762\u9ED1\u3001\u8EAB\u80D6\u3001\u58F0\u97F3\u4F4E\u6C89\u3001\u4E3E\u6B62\u9B3C\u795F\u3001\u76EE\u5149\u6E38\u79FB\u4E0D\u5B9A",
        \u4EBA\u4F53: "\u80BE\u810F\u3001\u8180\u80F1\u3001\u8033\u6735\u3001\u8840\u6DB2\u3001\u6CCC\u5C3F\u7CFB\u7EDF\u3001\u751F\u6B96\u5668\u5B98",
        \u9759\u7269: "\u6C34\u4EA7\u54C1\u3001\u9152\u7C7B\u3001\u54B8\u5473\u98DF\u54C1\u3001\u6BD2\u836F\u3001\u8239\u53EA\u3001\u6E14\u7F51\u3001\u9ED1\u8272\u7269\u54C1\u3001\u8D4C\u5177",
        \u8272\u5F69: "\u9ED1\u8272\u3001\u6DF1\u84DD\u8272",
        \u5176\u5B83: "\u5929\u84EC\u4E3B\u76D7\uFF0C\u4E34\u4E4B\u4E3B\u6709\u5077\u76D7\u7834\u8D22\u4E4B\u4E8B\u3002\u51E1\u6D4B\u5931\u7269\u96BE\u5BFB\uFF0C\u884C\u4EBA\u4E0D\u5F52\uFF0C\u5B98\u53F8\u4E0D\u5229\u3002\u4F46\u5229\u4E8E\u8C0B\u7565\u7B56\u5212\u3001\u4FA6\u67E5\u6697\u8BBF\u3002\u5929\u84EC\u843D\u5BAB\u770B\u5C0F\u5077\u65B9\u4F4D"
      }
    },
    \u5929\u82AE: {
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u897F\u5357",
      \u5366\u5BAB: "\u5764\u4E8C\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u661F\u6027: "\u5929\u82AE\u661F\u53C8\u540D\u5DE8\u95E8\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u897F\u5357\u65B9\u5764\u4E8C\u5BAB\uFF0C\u9634\u661F\uFF0C\u4E94\u884C\u5C5E\u571F\u3002\u65FA\u4E8E\u56DB\u5B63\u672B\uFF0C\u76F8\u4E8E\u590F\u5B63\uFF0C\u4F11\u4E8E\u79CB\u5B63\uFF0C\u56DA\u4E8E\u51AC\u5B63\uFF0C\u6B7B\u4E8E\u6625\u5B63\u3002\u56E0\u4E0E\u5B83\u4E2D\u6B7B\u95E8\u76F8\u5BF9\u5E94\uFF0C\u800C\u4E14\u5B83\u7684\u51FA\u6CA1\u4E0E\u75BE\u75C5\u6709\u5173\uFF0C\u6240\u4EE5\u628A\u5B83\u79F0\u4E3A\u75C5\u661F\u3002\u4EE5\u51F6\u661F\u8BBA\u3002\u5947\u95E8\u9884\u6D4B\u75BE\u75C5\u4E00\u822C\u4EE5\u5B83\u4E3A\u7528\u795E\uFF0C\u770B\u5B83\u843D\u5BAB\u53CA\u5176\u65FA\u76F8\u4F11\u56DA\uFF0C\u6765\u9884\u6D4B\u75C5\u7684\u90E8\u4F4D\u53CA\u8F7B\u91CD\u75C7\u72B6\u51B5\u3002\u5929\u79BD\u5BC4\u4E8E\u5929\u82AE\uFF0C\u5408\u79F0\u79BD\u82AE",
      \u5409\u51F6: "\u5927\u51F6\u4E4B\u661F\u3002\u4E3B\u75BE\u75C5\u707E\u5384\u3002\u6D4B\u75C5\u4EE5\u5929\u82AE\u4E3A\u7528\u795E\u3002\u5FCC\u6C42\u533B\u95EE\u836F\uFF0C\u9022\u4E4B\u591A\u75C5\u591A\u707E\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u95EE\u9898\u3001\u6BDB\u75C5\u3001\u9519\u8BEF\u3001\u5AC9\u5992\u3001\u5ACC\u6076\u3001\u8BFD\u8C24\u3001\u987D\u56FA\u3001\u963B\u788D\u3001\u4FDD\u5B88\u3001\u56FA\u6267\u3001\u8FDF\u7F13\u3001\u968F\u548C\u3001\u6D88\u6781\u3001\u75BE\u75C5",
        \u5929\u65F6: "\u5929\u4E95\u3001\u9634\u4E91\u3001\u96FE\u973E\u3001\u95F7\u70ED\u3001\u590F\u79CB\u4E4B\u4EA4\u3001\u96FE\u6C14\u3001\u6C99\u5C18\u66B4\u3001\u95F7\u70ED\u5929",
        \u5730\u7406: "\u5929\u4E95\u3001\u8D2B\u6C11\u533A\u3001\u5783\u573E\u5904\u7406\u573A\u3001\u7267\u573A\u3001\u5B66\u6821\u3001\u519C\u8D38\u5E02\u573A\u3001\u5546\u5E97\u3001\u533B\u9662\u3001\u4F5B\u5802\u3001\u4F1A\u9986\u3001\u8BCA\u6240",
        \u4EBA\u7269: "\u670B\u53CB\u3001\u8001\u5E08\u3001\u5B66\u751F\u3001\u75C5\u4EBA\u3001\u4EA7\u5987\u3001\u5987\u5973\u3001\u5927\u8179\u4EBA\u3001\u80A5\u80D6\u8005\u3001\u5B55\u5987\u3001\u623F\u4EA7\u6301\u6709\u4EBA\u3001\u56FE\u4E66\u7BA1\u7406\u5458\u3001\u533B\u751F",
        \u6027\u60C5: "\u56FA\u6267\u3001\u5FCD\u8010\u3001\u8D2A\u5FC3\u3001\u541D\u556C\u3001\u9000\u7F29\u3001\u5351\u964B\u3001\u968F\u548C\u3001\u6D88\u6781\u3001\u591A\u7591\u3001\u4FDD\u5B88",
        \u5F62\u6001: "\u9762\u9EC4\u4F53\u80D6\u3001\u52A8\u4F5C\u8FDF\u7F13\u3001\u5F62\u6001\u6D6E\u80BF",
        \u4EBA\u4F53: "\u80C3\u80A0\u75BE\u3001\u764C\u80BF\u3001\u8179\u75BE\u3001\u76AE\u80A4\u75C5\u3001\u4EA7\u5384\u3001\u5987\u79D1\u75C5\u3001\u80A5\u80D6\u75C7\u3001\u6162\u6027\u75C5",
        \u9759\u7269: "\u4E66\u7C4D\u3001\u5730\u56FE\u3001\u708A\u5177\u3001\u74E6\u7F50\u3001\u74F7\u5668\u3001\u5BB9\u5668\u3001\u7A7A\u7BB1\u3001\u836F\u7269\u3001\u75C5\u5386",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u9ED1\u8272",
        \u5176\u5B83: "\u5929\u82AE\u4E3A\u75C5\u661F\uFF0C\u51E1\u6D4B\u75C5\u4EE5\u5929\u82AE\u843D\u5BAB\u65AD\u75C5\u4E4B\u8F7B\u91CD\u3002\u5929\u82AE\u65FA\u76F8\u75C5\u91CD\uFF0C\u4F11\u56DA\u75C5\u8F7B\u3002\u5929\u79BD\u5BC4\u4E8E\u5929\u82AE\uFF0C\u5408\u79F0\u79BD\u82AE\u540C\u8BBA"
      }
    },
    \u5929\u51B2: {
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C",
      \u5366\u5BAB: "\u9707\u4E09\u5BAB",
      \u6027\u8D28: "\u5409",
      \u661F\u6027: "\u5929\u51B2\u661F\u53C8\u540D\u7984\u5B58\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u4E1C\u65B9\u9707\u4E09\u5BAB\uFF0C\u4E94\u884C\u5C5E\u6728\u3002\u65FA\u4E8E\u6625\u5B63\uFF0C\u76F8\u4E8E\u51AC\u5B63\uFF0C\u4F11\u4E8E\u590F\u5B63\uFF0C\u56DA\u4E8E\u56DB\u5B63\u672B\uFF0C\u6B7B\u4E8E\u79CB\u5B63\u3002\u5929\u51B2\u4E3A\u96F7\u9706\u9707\u52A8\u4E4B\u661F\uFF0C\u5982\u6625\u96F7\u60CA\u86F0\u4E07\u7269\u590D\u82CF\u3002\u6027\u6025\u800C\u6709\u9B44\u529B\uFF0C\u679C\u51B3\u52C7\u731B\u3002\u4E0E\u4F24\u95E8\u5BF9\u5E94\uFF0C\u597D\u52A8\u4E0D\u597D\u9759\uFF0C\u5409\u51F6\u5404\u534A\u3002\u5229\u4E8E\u4E3B\u52A8\u51FA\u51FB\u4E0D\u5229\u56FA\u5B88",
      \u5409\u51F6: "\u5C0F\u5409\u4E4B\u661F\u3002\u6027\u8E81\u597D\u52A8\u3002\u5229\u4E8E\u51FA\u884C\u3001\u5F81\u6218\u3001\u7ADE\u4E89\u3001\u4F53\u80B2\u3001\u6267\u6CD5\u3001\u519B\u4E8B\u884C\u52A8\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u884C\u52A8\u3001\u51B2\u51FB\u3001\u7ADE\u4E89\u3001\u4E89\u6597\u3001\u8FD0\u52A8\u3001\u5FEB\u901F\u3001\u679C\u65AD\u3001\u6B66\u52C7\u3001\u5192\u9669\u3001\u6025\u8E81\u3001\u5F00\u521B\u3001\u7206\u53D1\u3001\u60CA\u96F7",
        \u5929\u65F6: "\u96F7\u7535\u3001\u6625\u96F7\u3001\u5730\u9707\u3001\u72C2\u98CE\u3001\u66B4\u96E8\u521D\u6B47\u3001\u60CA\u86F0",
        \u5730\u7406: "\u9053\u8DEF\u3001\u6218\u573A\u3001\u8FD0\u52A8\u573A\u3001\u68EE\u6797\u3001\u95F9\u5E02\u533A\u3001\u9AD8\u901F\u516C\u8DEF\u3001\u8D5B\u573A\u3001\u64CD\u573A\u3001\u519B\u4E8B\u57FA\u5730",
        \u4EBA\u7269: "\u519B\u4EBA\u3001\u6B66\u5C06\u3001\u8FD0\u52A8\u5458\u3001\u53F8\u673A\u3001\u63A2\u9669\u5BB6\u3001\u957F\u7537\u3001\u8B66\u5BDF\u3001\u6D88\u9632\u5458\u3001\u5148\u950B\u3001\u521B\u4E1A\u8005",
        \u6027\u60C5: "\u52C7\u731B\u679C\u65AD\u3001\u6025\u8E81\u51B2\u52A8\u3001\u6B63\u76F4\u521A\u5F3A\u3001\u6562\u4E8E\u5192\u9669\u3001\u597D\u80DC\u4E89\u5F3A\u3001\u96F7\u5389\u98CE\u884C\u3001\u884C\u52A8\u6D3E",
        \u5F62\u6001: "\u8EAB\u6750\u9AD8\u5927\u3001\u58F0\u97F3\u6D2A\u4EAE\u3001\u9762\u8272\u9752\u9ED1\u3001\u6B65\u4F10\u77EB\u5065\u3001\u7CBE\u529B\u65FA\u76DB",
        \u4EBA\u4F53: "\u809D\u80C6\u3001\u8DB3\u90E8\u3001\u795E\u7ECF\u7CFB\u7EDF\u3001\u7B4B\u9AA8\u3001\u5DE6\u80C1\u3001\u56DB\u80A2",
        \u9759\u7269: "\u8F66\u8F86\u3001\u6B66\u5668\u3001\u4E50\u5668\u3001\u8FD0\u52A8\u5668\u6750\u3001\u9F13\u3001\u949F\u3001\u7B1B\u3001\u519B\u53F7",
        \u8272\u5F69: "\u78A7\u7EFF\u8272\u3001\u9752\u8272"
      }
    },
    \u5929\u8F85: {
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C\u5357",
      \u5366\u5BAB: "\u5DFD\u56DB\u5BAB",
      \u6027\u8D28: "\u5409",
      \u661F\u6027: "\u5929\u8F85\u661F\u53C8\u540D\u6587\u66F2\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u4E1C\u5357\u5DFD\u56DB\u5BAB\uFF0C\u4E94\u884C\u5C5E\u6728\u3002\u65FA\u4E8E\u6625\u5B63\uFF0C\u76F8\u4E8E\u51AC\u5B63\uFF0C\u4F11\u4E8E\u590F\u5B63\uFF0C\u56DA\u4E8E\u56DB\u5B63\u672B\uFF0C\u6B7B\u4E8E\u79CB\u5B63\u3002\u5929\u8F85\u4E3A\u6587\u660C\u4E4B\u661F\u3001\u8F85\u5F3C\u4E4B\u81E3\u3002\u4E3B\u6587\u5B66\u827A\u672F\u3001\u5B66\u672F\u6559\u80B2\u3001\u7B56\u7565\u8C0B\u5212\u3002\u6027\u6E29\u548C\u5584\u826F\u5982\u6625\u98CE\u62C2\u9762\u3002\u4E0E\u675C\u95E8\u76F8\u5BF9\u5E94\u3002\u5229\u4E8E\u6587\u5316\u6559\u80B2\u3001\u5B66\u672F\u7814\u7A76\u3001\u5B97\u6559\u4FE1\u4EF0",
      \u5409\u51F6: "\u5927\u5409\u4E4B\u661F\u3002\u5229\u8003\u8BD5\u3001\u6C42\u5B66\u3001\u6C42\u804C\u3001\u8C08\u5224\u3001\u7B56\u5212\u3001\u6559\u80B2\u3002\u6E29\u6587\u5C14\u96C5\u3001\u8F85\u5F3C\u4E4B\u81E3\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6587\u5316\u3001\u6559\u80B2\u3001\u7B56\u5212\u3001\u8F85\u52A9\u3001\u8C0B\u5212\u3001\u5F15\u5BFC\u3001\u4F20\u9053\u3001\u4FE1\u4EF0\u3001\u547D\u7406\u3001\u98CE\u6C34\u3001\u5B97\u6559\u3001\u5B66\u672F\u3001\u53C2\u8C0B",
        \u5929\u65F6: "\u548C\u98CE\u3001\u5FAE\u96E8\u3001\u6625\u5149\u660E\u5A9A\u3001\u98CE\u548C\u65E5\u4E3D\u3001\u5F69\u4E91\u3001\u6E05\u660E\u65F6\u8282",
        \u5730\u7406: "\u5B66\u6821\u3001\u4E66\u623F\u3001\u5BFA\u5E99\u3001\u56FE\u4E66\u9986\u3001\u56ED\u6797\u3001\u82B1\u5E02\u3001\u6559\u5802\u3001\u7814\u7A76\u673A\u6784\u3001\u6587\u5316\u4E2D\u5FC3",
        \u4EBA\u7269: "\u6587\u4EBA\u3001\u5B66\u8005\u3001\u6559\u5E08\u3001\u53C2\u8C0B\u3001\u987E\u95EE\u3001\u50E7\u9053\u3001\u5C3C\u59D1\u3001\u7267\u5E08\u3001\u957F\u5973\u3001\u8BBE\u8BA1\u5E08\u3001\u7B56\u5212\u5E08\u3001\u51FA\u7248\u4EBA",
        \u6027\u60C5: "\u6E29\u6587\u5C14\u96C5\u3001\u535A\u5B66\u591A\u624D\u3001\u5584\u4E8E\u8C0B\u5212\u3001\u5FC3\u601D\u7EC6\u817B\u3001\u8C26\u865A\u6709\u793C\u3001\u8010\u5FC3\u7EC6\u81F4\u3001\u5584\u4E8E\u8F85\u4F50",
        \u5F62\u6001: "\u6E05\u79C0\u6587\u96C5\u3001\u9762\u8272\u548C\u6DA6\u3001\u8EAB\u6750\u4FEE\u957F\u3001\u4E66\u5377\u6C14\u3001\u6C14\u8D28\u4F18\u96C5",
        \u4EBA\u4F53: "\u809D\u80C6\u3001\u5934\u53D1\u3001\u80A1\u90E8\u3001\u98CE\u6E7F\u3001\u795E\u7ECF\u7CFB\u7EDF\u3001\u6C14\u7BA1",
        \u9759\u7269: "\u4E66\u7C4D\u3001\u6587\u5177\u3001\u7ECF\u5377\u3001\u5B57\u753B\u3001\u4E50\u5668\u3001\u901A\u4FE1\u8BBE\u5907\u3001\u6559\u6750\u3001\u7ECF\u4E66",
        \u8272\u5F69: "\u9752\u7FE0\u8272\u3001\u7EFF\u8272"
      }
    },
    \u5929\u79BD: {
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E2D",
      \u5366\u5BAB: "\u4E2D\u4E94\u5BAB",
      \u6027\u8D28: "\u5409",
      \u661F\u6027: "\u5929\u79BD\u661F\u53C8\u540D\u5EC9\u8D1E\u661F\uFF0C\u5C45\u4E8E\u4E2D\u592E\u4E2D\u4E94\u5BAB\uFF0C\u4E94\u884C\u5C5E\u571F\u3002\u4E0A\u5E94\u5317\u6781\u5E1D\u661F\uFF0C\u4E3A\u56DB\u6B63\u4E4B\u67A2\u7EBD\u3002\u5929\u79BD\u5C45\u4E2D\u5BAB\u4E3A\u81F3\u5C0A\u4E4B\u4F4D\uFF0C\u7EDF\u9886\u516B\u65B9\u3001\u8C03\u548C\u56DB\u6B63\u3002\u4E2D\u5BAB\u65E0\u95E8\u65E0\u661F\u843D\u5165\uFF0C\u5929\u79BD\u5BC4\u4E8E\u5764\u4E8C\u5BAB\u5929\u82AE\uFF0C\u968F\u5929\u82AE\u4E00\u8D77\u8F6C\u5BAB\u5E03\u76D8\uFF0C\u5408\u79F0\u79BD\u82AE\u3002\u5929\u79BD\u4E3B\u4FE1\u7528\u8BDA\u5B9E\u3001\u6838\u5FC3\u67A2\u7EBD",
      \u5409\u51F6: "\u5927\u5409\u4E4B\u661F\u3002\u5C45\u4E2D\u8C03\u548C\uFF0C\u7EDF\u6444\u516B\u65B9\u3002\u5229\u4E8E\u8FD0\u7B79\u5E37\u5E44\u3001\u5C45\u4E2D\u8C03\u5EA6\u3001\u7EDF\u9886\u5168\u5C40\u3001\u6838\u5FC3\u51B3\u7B56\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u7EDF\u9886\u3001\u6838\u5FC3\u3001\u67A2\u7EBD\u3001\u4E2D\u5FC3\u3001\u8C03\u548C\u3001\u6743\u529B\u3001\u63A7\u5236\u3001\u4FE1\u7528\u3001\u5FE0\u8BDA\u3001\u4EC1\u4E49\u3001\u6743\u8861\u3001\u4E2D\u67A2",
        \u5929\u65F6: "\u5B63\u8282\u4EA4\u66FF\u4E4B\u9645\u3001\u9634\u6674\u4E0D\u5B9A\u3001\u56DB\u5B63\u571F\u65FA\u4E4B\u65F6",
        \u5730\u7406: "\u9996\u90FD\u3001\u4E2D\u5FC3\u533A\u57DF\u3001\u5341\u5B57\u8DEF\u53E3\u3001\u5E7F\u573A\u3001\u653F\u5E9C\u673A\u5173\u3001\u4EA4\u901A\u67A2\u7EBD\u3001\u6700\u9AD8\u6307\u6325\u6240",
        \u4EBA\u7269: "\u5E1D\u738B\u3001\u9996\u957F\u3001\u6838\u5FC3\u4EBA\u7269\u3001\u4E2D\u95F4\u4EBA\u3001\u8C03\u89E3\u8005\u3001\u4E3B\u7BA1\u3001\u67A2\u7EBD\u4EBA\u7269\u3001CEO",
        \u6027\u60C5: "\u7A33\u91CD\u5927\u65B9\u3001\u516C\u6B63\u65E0\u79C1\u3001\u5305\u5BB9\u539A\u91CD\u3001\u5FE0\u8BDA\u53EF\u9760\u3001\u5584\u4E8E\u7EDF\u7B79\u3001\u4E2D\u5EB8\u4E4B\u9053",
        \u5F62\u6001: "\u4F53\u6001\u7AEF\u6B63\u3001\u9762\u65B9\u539A\u91CD\u3001\u4E3E\u6B62\u6C89\u7A33\u3001\u4E0D\u504F\u4E0D\u501A",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u8179\u4E2D\u592E\u3001\u6D88\u5316\u7CFB\u7EDF",
        \u9759\u7269: "\u65D7\u5E1C\u3001\u5370\u7AE0\u3001\u6838\u5FC3\u8BBE\u5907\u3001\u63A7\u5236\u5668\u3001\u6307\u6325\u68D2\u3001\u5929\u5E73",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272"
      }
    },
    \u5929\u5FC3: {
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F\u5317",
      \u5366\u5BAB: "\u4E7E\u516D\u5BAB",
      \u6027\u8D28: "\u5409",
      \u661F\u6027: "\u5929\u5FC3\u661F\u53C8\u540D\u6B66\u66F2\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u897F\u5317\u4E7E\u516D\u5BAB\uFF0C\u4E94\u884C\u5C5E\u91D1\u3002\u65FA\u4E8E\u79CB\u5B63\uFF0C\u76F8\u4E8E\u56DB\u5B63\u672B\uFF0C\u4F11\u4E8E\u51AC\u5B63\uFF0C\u56DA\u4E8E\u6625\u5B63\uFF0C\u6B7B\u4E8E\u590F\u5B63\u3002\u5929\u5FC3\u4E3A\u533B\u836F\u4E4B\u661F\uFF0C\u517C\u4E3B\u9886\u5BFC\u51B3\u7B56\u3002\u56E0\u5C45\u4E7E\u4F4D\u8C61\u5F81\u5929\u4E4B\u5FC3\u810F\u3001\u81F3\u5C0A\u51B3\u65AD\u3002\u5584\u4E8E\u8BCA\u65AD\u5206\u6790\uFF0C\u4E00\u9488\u89C1\u8840\u3002\u4E0E\u5F00\u95E8\u5BF9\u5E94\uFF0C\u5229\u4E8E\u533B\u7597\u8BCA\u65AD\u3001\u6280\u672F\u9769\u65B0\u3001\u9886\u5BFC\u51B3\u7B56",
      \u5409\u51F6: "\u5927\u5409\u4E4B\u661F\u3002\u5229\u6C42\u533B\u95EE\u836F\u3001\u9886\u5BFC\u51B3\u7B56\u3001\u6280\u672F\u9769\u65B0\u3001\u4FEE\u7406\u7EF4\u62A4\u3002\u6D4B\u75C5\u9047\u5929\u5FC3\u4E3B\u826F\u533B\u53EF\u6CBB\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u9886\u5BFC\u3001\u51B3\u7B56\u3001\u5224\u65AD\u3001\u533B\u836F\u3001\u4FEE\u7406\u3001\u6539\u9769\u3001\u6280\u672F\u3001\u8BCA\u65AD\u3001\u88C1\u51B3\u3001\u6539\u9020\u3001\u66F4\u65B0\u3001\u5FC3\u810F",
        \u5929\u65F6: "\u6674\u5929\u3001\u79CB\u9AD8\u6C14\u723D\u3001\u51B0\u971C\u3001\u6674\u7A7A\u4E07\u91CC\u3001\u5BD2\u51C9\u5929\u3001\u897F\u5317\u98CE",
        \u5730\u7406: "\u533B\u9662\u3001\u653F\u5E9C\u3001\u9996\u90FD\u3001\u9AD8\u697C\u3001\u53F8\u4EE4\u90E8\u3001\u6CD5\u9662\u3001\u5B9E\u9A8C\u5BA4\u3001\u4FEE\u7406\u5382",
        \u4EBA\u7269: "\u533B\u751F\u3001\u9886\u5BFC\u3001\u7236\u4EB2\u3001\u957F\u5B98\u3001\u5DE5\u7A0B\u5E08\u3001\u4FEE\u7406\u5DE5\u3001\u9662\u957F\u3001\u6280\u672F\u4E13\u5BB6\u3001\u836F\u5242\u5E08",
        \u6027\u60C5: "\u679C\u65AD\u521A\u5065\u3001\u5FC3\u601D\u7F1C\u5BC6\u3001\u5584\u4E8E\u5206\u6790\u8BCA\u65AD\u3001\u9886\u5BFC\u529B\u5F3A\u3001\u6B63\u4E49\u51DB\u7136\u3001\u4E00\u9488\u89C1\u8840",
        \u5F62\u6001: "\u9762\u65B9\u989D\u5BBD\u3001\u8EAB\u4F53\u5F3A\u5065\u3001\u6C14\u5B87\u8F69\u6602\u3001\u76EE\u5149\u5982\u70AC",
        \u4EBA\u4F53: "\u5934\u90E8\u3001\u9AA8\u9ABC\u3001\u80BA\u3001\u5927\u80A0\u3001\u80F8\u90E8\u3001\u5FC3\u810F\u529F\u80FD",
        \u9759\u7269: "\u836F\u7269\u3001\u533B\u7597\u5668\u68B0\u3001\u5DE5\u5177\u3001\u949F\u8868\u3001\u7CBE\u5BC6\u4EEA\u5668\u3001\u91D1\u5C5E\u5668\u5177\u3001\u542C\u8BCA\u5668",
        \u8272\u5F69: "\u767D\u8272\u3001\u94F6\u8272",
        \u5176\u5B83: "\u5929\u5FC3\u4E3A\u533B\u836F\u661F\uFF0C\u6D4B\u75C5\u9047\u5929\u5FC3\u4E3B\u6709\u826F\u533B\u6551\u6CBB\u3002\u5929\u5FC3\u843D\u5BAB\u770B\u533B\u9662\u65B9\u4F4D\u3001\u533B\u751F\u6C34\u5E73"
      }
    },
    \u5929\u67F1: {
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F",
      \u5366\u5BAB: "\u5151\u4E03\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u661F\u6027: "\u5929\u67F1\u661F\u53C8\u540D\u7834\u519B\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u6B63\u897F\u5151\u4E03\u5BAB\uFF0C\u4E94\u884C\u5C5E\u91D1\u3002\u65FA\u4E8E\u79CB\u5B63\uFF0C\u76F8\u4E8E\u56DB\u5B63\u672B\uFF0C\u4F11\u4E8E\u51AC\u5B63\uFF0C\u56DA\u4E8E\u6625\u5B63\uFF0C\u6B7B\u4E8E\u590F\u5B63\u3002\u5929\u67F1\u4E3A\u6BC1\u6298\u4E4B\u661F\uFF0C\u4E3B\u7834\u574F\u6BC1\u635F\u3001\u8A00\u8BED\u53E3\u820C\u3002\u56E0\u5151\u4E3A\u53E3\uFF0C\u5929\u67F1\u5584\u4E8E\u8A00\u8F9E\u8FA9\u8BBA\u4F46\u4E5F\u4E3B\u6BC1\u8C24\u7834\u574F\u3002\u4E0E\u60CA\u95E8\u5BF9\u5E94\u3002\u5229\u4E8E\u53E3\u624D\u8FA9\u8BBA\u3001\u8BB2\u6F14\u6559\u5B66\uFF0C\u4E0D\u5229\u5EFA\u8BBE\u53D1\u5C55",
      \u5409\u51F6: "\u51F6\u661F\u3002\u4E3B\u53E3\u820C\u662F\u975E\u3001\u7834\u574F\u6BC1\u635F\u3001\u6BC1\u8C24\u3002\u5229\u4E8E\u53E3\u624D\u8FA9\u8BBA\u3001\u6F14\u8BF4\u8BB2\u5B66\u3001\u6CD5\u5F8B\u8BC9\u8BBC\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u60CA\u6050\u3001\u5947\u602A\u3001\u523A\u6FC0\u3001\u5403\u60CA\u3001\u8BBD\u523A\u3001\u6050\u614C\u3001\u58F0\u97F3\u3001\u5B98\u975E\u3001\u53E3\u820C\u662F\u975E\u3001\u6BC1\u635F\u3001\u7834\u574F\u3001\u8FA9\u8BBA\u3001\u97F3\u4E50",
        \u5929\u65F6: "\u72C2\u98CE\u66B4\u96E8\u3001\u79CB\u98CE\u3001\u96F7\u9E23\u3001\u6B8B\u8679\u3001\u51C9\u723D\u3001\u971C\u964D\u665A\u79CB\u3001\u60CA\u96F7",
        \u5730\u7406: "\u6E56\u6CCA\u3001\u6CBC\u6CFD\u3001\u6C34\u5E93\u3001\u76C6\u5730\u3001\u95F9\u5E02\u3001\u6B4C\u5385\u3001\u5A31\u4E50\u573A\u6240\u3001\u7403\u573A\u3001\u6F14\u64AD\u5385\u3001\u6CD5\u5EAD",
        \u4EBA\u7269: "\u5F8B\u5E08\u3001\u6B4C\u661F\u3001\u7EAA\u68C0\u76D1\u5BDF\u4EBA\u5458\u3001\u519B\u4EBA\u3001\u5916\u4EA4\u5B98\u3001\u7259\u79D1\u533B\u751F\u3001\u6F14\u8BF4\u5BB6\u3001\u4E3B\u6301\u4EBA",
        \u6027\u60C5: "\u80FD\u8BF4\u4F1A\u9053\u3001\u5C16\u523B\u5584\u8FA9\u3001\u60CA\u6050\u4E0D\u5B89\u3001\u5FC3\u4E8B\u91CD\u91CD\u3001\u7834\u574F\u529B\u5F3A\u3001\u5584\u4E8E\u8868\u8FBE",
        \u5F62\u6001: "\u9762\u767D\u97F3\u6E05\u3001\u4F53\u6001\u8F7B\u76C8\u3001\u5634\u5507\u8584\u800C\u7075\u6D3B",
        \u4EBA\u4F53: "\u5589\u5499\u3001\u58F0\u5E26\u3001\u7259\u9F7F\u3001\u80BA\u90E8\u3001\u6C14\u7BA1\u3001\u53E3\u8154",
        \u9759\u7269: "\u949F\u94C3\u3001\u94C1\u5668\u3001\u95F9\u949F\u3001\u7535\u8BDD\u3001\u4E50\u5668\u3001\u97AD\u70AE\u3001\u5587\u53ED\u3001\u8BDD\u7B52\u3001\u526A\u5200",
        \u8272\u5F69: "\u767D\u8272\u3001\u91D1\u8272\u3001\u94F6\u767D\u8272",
        \u5176\u5B83: "\u5929\u67F1\u4E3B\u53E3\u820C\u7834\u574F\uFF0C\u4E34\u4E4B\u4E3B\u6709\u53E3\u820C\u4E89\u8BBC\u4E4B\u4E8B\u3002\u4F46\u5229\u4E8E\u6F14\u8BB2\u8FA9\u8BBA\u3001\u6CD5\u5F8B\u8BC9\u8BBC\u3001\u6B4C\u5531\u8868\u6F14"
      }
    },
    \u5929\u4EFB: {
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E1C\u5317",
      \u5366\u5BAB: "\u826E\u516B\u5BAB",
      \u6027\u8D28: "\u5409",
      \u661F\u6027: "\u5929\u4EFB\u661F\u53C8\u540D\u5DE6\u8F85\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u4E1C\u5317\u826E\u516B\u5BAB\uFF0C\u4E94\u884C\u5C5E\u571F\u3002\u65FA\u4E8E\u56DB\u5B63\u672B\uFF0C\u76F8\u4E8E\u590F\u5B63\uFF0C\u4F11\u4E8E\u79CB\u5B63\uFF0C\u56DA\u4E8E\u51AC\u5B63\uFF0C\u6B7B\u4E8E\u6625\u5B63\u3002\u5929\u4EFB\u4E3A\u6148\u5584\u4E4B\u661F\uFF0C\u5982\u540C\u5C71\u4E4B\u4EC1\u539A\u3001\u80FD\u4EFB\u4E07\u7269\u3002\u4E3B\u5FE0\u539A\u4EC1\u6148\u3001\u8E0F\u5B9E\u7A33\u5065\u3001\u79EF\u5FB7\u884C\u5584\u3002\u4E0E\u751F\u95E8\u5BF9\u5E94\uFF0C\u5229\u4E8E\u6C42\u8D22\u7F6E\u4EA7\u3001\u79EF\u5584\u79EF\u5FB7\u3001\u5B89\u7A33\u5B88\u6210",
      \u5409\u51F6: "\u5C0F\u5409\u4E4B\u661F\u3002\u5229\u6C42\u8D22\u3001\u7F6E\u4EA7\u3001\u519C\u7267\u3001\u6148\u5584\u3001\u79EF\u5FB7\u3001\u5B89\u5C45\u3002\u7A33\u91CD\u8E0F\u5B9E\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5FE0\u539A\u3001\u6148\u5584\u3001\u4EC1\u4E49\u3001\u50A8\u84C4\u3001\u79EF\u7D2F\u3001\u7A33\u56FA\u3001\u7EE7\u627F\u3001\u4FE1\u4EF0\u3001\u4FEE\u884C\u3001\u5B88\u6210\u3001\u4E0D\u52A8\u4EA7\u3001\u539A\u9053",
        \u5929\u65F6: "\u4E91\u96FE\u3001\u5C71\u5C9A\u3001\u65E9\u6625\u3001\u8584\u96FE\u7B3C\u7F69\u3001\u6668\u66E6\u3001\u5BD2\u6C14\u6E10\u9000",
        \u5730\u7406: "\u5C71\u5730\u3001\u4E18\u9675\u3001\u5BFA\u5E99\u3001\u575F\u5730\u3001\u4ED3\u5E93\u3001\u94F6\u884C\u3001\u5824\u575D\u3001\u5173\u53E3\u3001\u77F3\u9636\u3001\u57CE\u5899",
        \u4EBA\u7269: "\u6148\u5584\u5BB6\u3001\u519C\u6C11\u3001\u50E7\u4EBA\u3001\u5C11\u7537\u3001\u5FE0\u539A\u4E4B\u4EBA\u3001\u770B\u95E8\u4EBA\u3001\u7EE7\u627F\u8005\u3001\u4FDD\u7BA1\u5458\u3001\u516C\u52A1\u5458",
        \u6027\u60C5: "\u5FE0\u539A\u8001\u5B9E\u3001\u8E0F\u5B9E\u80AF\u5E72\u3001\u4EC1\u6148\u5BBD\u5BB9\u3001\u4FDD\u5B88\u7A33\u91CD\u3001\u4EFB\u52B3\u4EFB\u6028\u3001\u77E5\u8DB3\u5E38\u4E50",
        \u5F62\u6001: "\u8EAB\u6750\u6566\u539A\u3001\u9762\u9EC4\u65B9\u6B63\u3001\u6B65\u6001\u6C89\u7A33\u3001\u6734\u5B9E\u65E0\u534E",
        \u4EBA\u4F53: "\u624B\u6307\u3001\u5173\u8282\u3001\u80CC\u90E8\u3001\u813E\u80C3\u3001\u9F3B\u5B50\u3001\u9AA8\u8282\u3001\u810A\u67F1",
        \u9759\u7269: "\u77F3\u5934\u3001\u9676\u5668\u3001\u5BB6\u5177\u3001\u623F\u4EA7\u5951\u7EA6\u3001\u571F\u7279\u4EA7\u3001\u7CAE\u98DF\u3001\u79CD\u5B50\u3001\u50A8\u84C4",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272\u3001\u68D5\u8272"
      }
    },
    \u5929\u82F1: {
      \u4E94\u884C: "\u706B",
      \u65B9\u4F4D: "\u5357",
      \u5366\u5BAB: "\u79BB\u4E5D\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u661F\u6027: "\u5929\u82F1\u661F\u53C8\u540D\u53F3\u5F3C\u661F\uFF0C\u539F\u59CB\u5BAB\u4F4D\u5728\u6B63\u5357\u79BB\u4E5D\u5BAB\uFF0C\u4E94\u884C\u5C5E\u706B\u3002\u65FA\u4E8E\u590F\u5B63\uFF0C\u76F8\u4E8E\u6625\u5B63\uFF0C\u4F11\u4E8E\u56DB\u5B63\u672B\uFF0C\u56DA\u4E8E\u79CB\u5B63\uFF0C\u6B7B\u4E8E\u51AC\u5B63\u3002\u5929\u82F1\u4E3A\u706B\u7130\u4E4B\u661F\uFF0C\u79BB\u706B\u9644\u4E3D\u3001\u5149\u660E\u534E\u7F8E\u4F46\u5185\u865A\u3002\u4E3B\u5149\u5F69\u8000\u76EE\u800C\u534E\u800C\u4E0D\u5B9E\uFF0C\u5982\u70DF\u82B1\u7EDA\u70C2\u4F46\u8F6C\u77AC\u5373\u901D\u3002\u4E0E\u666F\u95E8\u5BF9\u5E94\u3002\u5229\u4E8E\u6587\u827A\u8868\u6F14\u3001\u5BA3\u4F20\u5E7F\u544A\uFF0C\u4E0D\u5229\u6301\u4E45\u4E4B\u4E8B",
      \u5409\u51F6: "\u4E2D\u51F6\u4E4B\u661F\u3002\u4E3B\u8840\u5149\u3001\u706B\u707E\u3001\u865A\u540D\u3001\u534E\u800C\u4E0D\u5B9E\u3002\u5229\u4E8E\u6587\u827A\u3001\u7F8E\u672F\u3001\u6F14\u51FA\u3001\u8003\u8BD5\u3001\u5BA3\u4F20\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5149\u660E\u3001\u534E\u4E3D\u3001\u865A\u8363\u3001\u540D\u58F0\u3001\u6587\u91C7\u3001\u7F8E\u4E3D\u3001\u70AB\u8000\u3001\u8868\u6F14\u3001\u5BA3\u4F20\u3001\u706B\u5019\u3001\u6587\u4E66\u3001\u4FE1\u606F\u3001\u865A\u540D",
        \u5929\u65F6: "\u70C8\u65E5\u3001\u706B\u70E7\u4E91\u3001\u95EA\u7535\u3001\u5E72\u65F1\u3001\u5F69\u8679\u3001\u9177\u6691\u3001\u70C8\u7130\u3001\u9713\u8679",
        \u5730\u7406: "\u706B\u573A\u3001\u7A91\u7089\u3001\u53A8\u623F\u3001\u5267\u9662\u3001\u706F\u5854\u3001\u7F8E\u672F\u9986\u3001\u7535\u5F71\u9662\u3001\u591C\u603B\u4F1A\u3001\u9713\u8679\u706F\u5904\u3001\u666F\u70B9",
        \u4EBA\u7269: "\u6587\u827A\u5DE5\u4F5C\u8005\u3001\u753B\u5BB6\u3001\u7F8E\u5BB9\u5E08\u3001\u4E2D\u5973\u3001\u6D88\u9632\u5458\u3001\u6F14\u5458\u3001\u6A21\u7279\u3001\u6444\u5F71\u5E08\u3001\u7F51\u7EA2\u3001\u5316\u5986\u5E08",
        \u6027\u60C5: "\u70ED\u60C5\u5954\u653E\u3001\u865A\u8363\u6D6E\u534E\u3001\u5584\u4E8E\u8868\u73B0\u3001\u6025\u8E81\u6613\u6012\u3001\u6CE8\u91CD\u5916\u8868\u3001\u7231\u9762\u5B50\u3001\u77ED\u6682\u70ED\u60C5",
        \u5F62\u6001: "\u9762\u7EA2\u6709\u5149\u3001\u5BB9\u989C\u79C0\u4E3D\u3001\u4E3E\u6B62\u5F20\u626C\u3001\u8863\u7740\u534E\u4E3D",
        \u4EBA\u4F53: "\u5FC3\u810F\u3001\u773C\u775B\u3001\u8840\u538B\u3001\u5C0F\u80A0\u3001\u8840\u6DB2\u5FAA\u73AF\u3001\u89C6\u529B",
        \u9759\u7269: "\u706F\u706B\u3001\u7535\u5668\u3001\u5316\u5986\u54C1\u3001\u753B\u4F5C\u3001\u70DF\u82B1\u3001\u7130\u706B\u3001\u5E7F\u544A\u724C\u3001\u8367\u5E55\u3001\u7167\u76F8\u673A",
        \u8272\u5F69: "\u7EA2\u8272\u3001\u7D2B\u8272\u3001\u7C89\u8272\u3001\u5F69\u8679\u8272",
        \u5176\u5B83: "\u5929\u82F1\u4E3B\u865A\u534E\uFF0C\u4E34\u4E4B\u4E3B\u4E8B\u6709\u540D\u65E0\u5B9E\u3002\u6D4B\u4E8B\u4E3B\u534E\u800C\u4E0D\u5B9E\u3001\u864E\u5934\u86C7\u5C3E\u3002\u4F46\u5229\u4E8E\u5BA3\u4F20\u5305\u88C5\u3001\u6587\u827A\u521B\u4F5C"
      }
    }
  };

  // src/data/ba_men.json
  var ba_men_default = {
    \u5F00\u95E8: {
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F\u5317",
      \u5366\u5BAB: "\u4E7E\u516D\u5BAB",
      \u6027\u8D28: "\u5927\u5409",
      \u95E8\u6027: "\u5F00\u95E8\u5C45\u4E7E\u516D\u5BAB\uFF0C\u4E94\u884C\u5C5E\u91D1\u3002\u4E3A\u5409\u95E8\u4E4B\u9996\u3001\u4E09\u5409\u95E8\u4E4B\u4E00\u3002\u4E7E\u4E3A\u5929\u4E3A\u541B\uFF0C\u5F00\u95E8\u5982\u5E1D\u738B\u5F00\u671D\u3001\u5927\u95E8\u6D1E\u5F00\uFF0C\u4E07\u4E8B\u7686\u901A\u3002\u4E3B\u5F00\u521B\u53D1\u5C55\u3001\u5927\u4E8B\u5F00\u5934\u3001\u516C\u5F00\u884C\u4E8B\u3002\u4E0E\u5929\u5FC3\u661F\u5BF9\u5E94\u3002\u51E1\u6C42\u5B98\u3001\u51FA\u884C\u3001\u5F00\u4E1A\u3001\u5EFA\u529F\u7ACB\u4E1A\u7686\u5B9C\u3002\u5F00\u95E8\u4E3A\u4E8B\u4E1A\u4E4B\u95E8\uFF0C\u6D4B\u5DE5\u4F5C\u4EE5\u5F00\u95E8\u4E3A\u7528\u795E\u4E4B\u4E00",
      \u5409\u51F6: "\u5927\u5409\u4E4B\u95E8\u3002\u5229\u5F00\u4E1A\u3001\u6C42\u5B98\u3001\u8FDC\u884C\u3001\u51FA\u5F81\u3001\u8C08\u5224\u3001\u7B7E\u7EA6\u3002\u8BF8\u4E8B\u5F00\u5934\u5927\u5409\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5F00\u62D3\u3001\u521B\u4E1A\u3001\u5F00\u7AEF\u3001\u5F00\u59CB\u3001\u5F00\u653E\u3001\u51FA\u53D1\u3001\u542F\u52A8\u3001\u516C\u5F00\u3001\u653F\u52A1\u3001\u5B98\u8FD0\u3001\u5347\u8FC1\u3001\u5EFA\u529F",
        \u5929\u65F6: "\u6674\u6717\u3001\u79CB\u9AD8\u6C14\u723D\u3001\u5929\u9AD8\u4E91\u6DE1\u3001\u4E07\u91CC\u65E0\u4E91",
        \u5730\u7406: "\u653F\u5E9C\u673A\u5173\u3001\u5927\u516C\u53F8\u3001\u57CE\u5E02\u5165\u53E3\u3001\u673A\u573A\u3001\u5F00\u9614\u5730\u5E26\u3001\u5546\u4E1A\u4E2D\u5FC3\u3001\u9996\u957F\u529E\u516C\u5BA4",
        \u4EBA\u7269: "\u9886\u5BFC\u3001\u5B98\u5458\u3001\u4F01\u4E1A\u5BB6\u3001\u5F00\u62D3\u8005\u3001\u7236\u4EB2\u3001\u9996\u957F\u3001\u8001\u677F\u3001\u529F\u81E3",
        \u6027\u60C5: "\u521A\u5065\u6709\u529B\u3001\u679C\u65AD\u82F1\u660E\u3001\u5F00\u6717\u5927\u65B9\u3001\u5149\u660E\u78CA\u843D\u3001\u5145\u6EE1\u81EA\u4FE1\u3001\u8FDB\u53D6\u5FC3\u5F3A",
        \u4EBA\u4F53: "\u5934\u90E8\u3001\u9AA8\u9ABC\u3001\u80BA\u3001\u5927\u80A0\u3001\u53F3\u817F",
        \u9759\u7269: "\u94A5\u5319\u3001\u5F00\u5173\u3001\u95E8\u7A97\u3001\u91D1\u5C5E\u5668\u5177\u3001\u5370\u7AE0\u3001\u8BC1\u4EF6\u3001\u624B\u8868\u3001\u9AD8\u6863\u7269\u54C1",
        \u8272\u5F69: "\u767D\u8272\u3001\u91D1\u8272\u3001\u94F6\u8272",
        \u5176\u5B83: "\u5F00\u95E8\u4E3A\u5409\u95E8\u4E4B\u9996\uFF0C\u4E34\u4E4B\u4E3B\u4E8B\u4E1A\u6709\u6210\u3001\u524D\u9014\u5149\u660E\u3002\u6D4B\u5DE5\u4F5C\u770B\u5F00\u95E8\uFF0C\u6D4B\u5B98\u8FD0\u770B\u5F00\u95E8\u3002\u4EE3\u8868\u5F00\u59CB\u3001\u521B\u4E1A\u3001\u5916\u51FA\u3001\u516C\u52A1\u3001\u664B\u5347\u7B49"
      }
    },
    \u4F11\u95E8: {
      \u4E94\u884C: "\u6C34",
      \u65B9\u4F4D: "\u5317",
      \u5366\u5BAB: "\u574E\u4E00\u5BAB",
      \u6027\u8D28: "\u5927\u5409",
      \u95E8\u6027: "\u4F11\u95E8\u5C45\u574E\u4E00\u5BAB\uFF0C\u4E94\u884C\u5C5E\u6C34\u3002\u4E3A\u4E09\u5409\u95E8\u4E4B\u4E00\u3002\u574E\u6C34\u4E3B\u667A\u6210\u8C0B\uFF0C\u4F11\u5373\u5B89\u95F2\u4EAB\u798F\u4E4B\u610F\u3002\u4F11\u95E8\u5229\u4E8E\u4F11\u517B\u751F\u606F\u3001\u8D35\u4EBA\u6276\u6301\u3002\u4E0E\u5929\u84EC\u661F\u5BF9\u5E94\u3002\u51E1\u6C42\u8D35\u4EBA\u3001\u4E0A\u4E66\u9648\u4E8B\u3001\u62DC\u8BBF\u9886\u5BFC\u7686\u5B9C\u3002\u4F11\u95E8\u6709\u6697\u4E2D\u8D35\u4EBA\u76F8\u52A9\u4E4B\u8C61\u3002\u6D4B\u6C42\u4EBA\u529E\u4E8B\u4EE5\u4F11\u95E8\u4E3A\u8981",
      \u5409\u51F6: "\u5927\u5409\u4E4B\u95E8\u3002\u5229\u4F11\u606F\u3001\u517B\u751F\u3001\u8BBF\u53CB\u3001\u6C42\u8D35\u4EBA\u3001\u4E0A\u4E66\u9648\u4E8B\u3001\u62DC\u8BBF\u9886\u5BFC\u3002\u8D35\u4EBA\u591A\u52A9\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u4F11\u606F\u3001\u5B89\u9038\u3001\u559C\u4E50\u3001\u4F11\u95F2\u3001\u505C\u987F\u3001\u517B\u751F\u3001\u5E2E\u52A9\u3001\u6276\u6301\u3001\u62DC\u8BBF\u3001\u8D35\u4EBA\u3001\u9760\u5C71\u3001\u6069\u60E0",
        \u5929\u65F6: "\u591C\u665A\u3001\u51AC\u65E5\u3001\u96E8\u6C34\u3001\u6708\u8272\u6E05\u660E\u3001\u5B89\u9759\u591C\u665A",
        \u5730\u7406: "\u4F11\u606F\u573A\u6240\u3001\u8336\u9986\u3001\u9152\u5E97\u3001\u6E29\u6CC9\u3001\u6C34\u8FB9\u5EA6\u5047\u6751\u3001\u516C\u56ED\u3001\u7597\u517B\u9662\u3001\u9AD8\u7EA7\u4F1A\u6240",
        \u4EBA\u7269: "\u8D35\u4EBA\u3001\u4E2D\u5E74\u7537\u5B50\u3001\u516C\u52A1\u5458\u3001\u4F11\u95F2\u8005\u3001\u9000\u4F11\u8005\u3001\u517B\u751F\u8005\u3001\u6069\u4EBA\u3001\u9760\u5C71",
        \u6027\u60C5: "\u6C89\u7A33\u5B89\u9038\u3001\u5584\u4E8E\u4EA4\u9645\u3001\u548C\u6C14\u5F85\u4EBA\u3001\u6709\u9760\u5C71\u3001\u5FC3\u6001\u5E73\u548C\u3001\u4E50\u4E8E\u52A9\u4EBA",
        \u4EBA\u4F53: "\u80BE\u810F\u3001\u8033\u6735\u3001\u8840\u6DB2\u3001\u6CCC\u5C3F\u7CFB\u7EDF\u3001\u8170\u90E8",
        \u9759\u7269: "\u6C99\u53D1\u3001\u8336\u5177\u3001\u9152\u676F\u3001\u5E8A\u94FA\u3001\u4F11\u95F2\u7528\u54C1\u3001\u540D\u7247\u3001\u793C\u54C1",
        \u8272\u5F69: "\u9ED1\u8272\u3001\u6DF1\u84DD\u8272",
        \u5176\u5B83: "\u4F11\u95E8\u4E3B\u8D35\u4EBA\u4E34\u95E8\uFF0C\u6C42\u5B98\u6C42\u540D\u5927\u5409\u3002\u6697\u4E2D\u6709\u8D35\u4EBA\u6276\u6301\u3002\u4EE3\u8868\u4F11\u606F\u3001\u62DC\u8BBF\u3001\u8BF7\u5BA2\u3001\u5BB4\u4F1A\u3001\u6C42\u4EBA\u529E\u4E8B\u7B49"
      }
    },
    \u751F\u95E8: {
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E1C\u5317",
      \u5366\u5BAB: "\u826E\u516B\u5BAB",
      \u6027\u8D28: "\u5927\u5409",
      \u95E8\u6027: "\u751F\u95E8\u5C45\u826E\u516B\u5BAB\uFF0C\u4E94\u884C\u5C5E\u571F\u3002\u4E3A\u4E09\u5409\u95E8\u4E4B\u4E00\u3002\u826E\u4E3A\u5C71\u4E3A\u6B62\u4E3A\u751F\uFF0C\u751F\u95E8\u5982\u5927\u5730\u751F\u53D1\u4E07\u7269\u3001\u751F\u8D22\u6709\u9053\u3002\u4E3B\u751F\u8D22\u6DFB\u4E01\u3001\u7E41\u884D\u6ECB\u751F\u3002\u4E0E\u5929\u4EFB\u661F\u5BF9\u5E94\u3002\u51E1\u6C42\u8D22\u3001\u7ECF\u5546\u3001\u7F6E\u4EA7\u3001\u6295\u8D44\u7686\u5B9C\u3002\u751F\u95E8\u4E3A\u8D22\u95E8\uFF0C\u6D4B\u8D22\u8FD0\u4EE5\u751F\u95E8\u4E3A\u7528\u795E\u4E4B\u4E00",
      \u5409\u51F6: "\u5927\u5409\u4E4B\u95E8\u3002\u5229\u6C42\u8D22\u3001\u7F6E\u4EA7\u3001\u7ECF\u5546\u3001\u5AC1\u5A36\u3001\u751F\u80B2\u3002\u8D22\u8FD0\u6700\u4F73\u4E4B\u95E8\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u751F\u4EA7\u3001\u521B\u9020\u3001\u53D1\u5C55\u3001\u6210\u957F\u3001\u5229\u6DA6\u3001\u8D22\u5BCC\u3001\u751F\u80B2\u3001\u79EF\u84C4\u3001\u5F00\u59CB\u3001\u5174\u65FA\u3001\u7E41\u884D\u3001\u8425\u6536",
        \u5929\u65F6: "\u65E9\u6625\u3001\u6668\u66E6\u3001\u4E07\u7269\u590D\u82CF\u4E4B\u9645\u3001\u6625\u6696\u82B1\u5F00",
        \u5730\u7406: "\u94F6\u884C\u3001\u5546\u573A\u3001\u4ED3\u5E93\u3001\u519C\u573A\u3001\u5C71\u5761\u3001\u623F\u4EA7\u516C\u53F8\u3001\u5E02\u573A\u3001\u8D2D\u7269\u4E2D\u5FC3\u3001\u6295\u8D44\u4EA4\u6613\u6240",
        \u4EBA\u7269: "\u5546\u4EBA\u3001\u94F6\u884C\u5BB6\u3001\u623F\u4EA7\u5546\u3001\u5C11\u7537\u3001\u5B55\u5987\u3001\u7ECF\u7EAA\u4EBA\u3001\u6295\u8D44\u8005\u3001\u8001\u677F",
        \u6027\u60C5: "\u8E0F\u5B9E\u7A33\u91CD\u3001\u5584\u4E8E\u7ECF\u8425\u3001\u7CBE\u6253\u7EC6\u7B97\u3001\u521B\u9020\u529B\u5F3A\u3001\u6709\u751F\u610F\u5934\u8111\u3001\u77E5\u8DB3\u5E38\u4E50",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u624B\u6307\u3001\u9F3B\u5B50\u3001\u808C\u8089\u3001\u5173\u8282\u3001\u6D88\u5316\u7CFB\u7EDF",
        \u9759\u7269: "\u94B1\u5E01\u3001\u5B58\u6298\u3001\u623F\u5951\u3001\u5546\u54C1\u3001\u79CD\u5B50\u3001\u571F\u4EA7\u54C1\u3001\u5408\u540C\u3001\u8D44\u4EA7\u8BC1\u4E66",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272",
        \u5176\u5B83: "\u751F\u95E8\u4E3B\u8D22\uFF0C\u4E34\u4E4B\u6C42\u8D22\u5FC5\u5F97\u3002\u5229\u4E8E\u505A\u751F\u610F\u3001\u4E70\u5356\u623F\u4EA7\u3001\u6295\u8D44\u7406\u8D22\u3002\u4EE3\u8868\u521B\u4E1A\u3001\u8D5A\u94B1\u3001\u751F\u610F\u3001\u6000\u5B55\u3001\u7F6E\u4E1A\u7B49"
      }
    },
    \u4F24\u95E8: {
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C",
      \u5366\u5BAB: "\u9707\u4E09\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u95E8\u6027: "\u4F24\u95E8\u5C45\u9707\u4E09\u5BAB\uFF0C\u4E94\u884C\u5C5E\u6728\u3002\u9707\u96F7\u60CA\u52A8\u3001\u4F24\u95E8\u5982\u96F7\u51FB\u52A8\u8361\u3002\u4E3B\u4F24\u5BB3\u635F\u5931\u3001\u4E89\u6597\u662F\u975E\u3002\u4E0E\u5929\u51B2\u661F\u5BF9\u5E94\u3002\u52A8\u5219\u751F\u707E\uFF0C\u51FA\u884C\u591A\u4E8B\u3002\u4F46\u5229\u4E8E\u8FFD\u6355\u8FFD\u503A\u3001\u6267\u6CD5\u7ADE\u6280\u3001\u9A7E\u8F66\u51FA\u884C\uFF08\u56E0\u4F24\u95E8\u4E3B\u8FD0\u52A8\u4E0E\u8F66\u8F86\uFF09\u3002\u6D4B\u8F66\u8F86\u884C\u7A0B\u770B\u4F24\u95E8",
      \u5409\u51F6: "\u51F6\u95E8\u3002\u4E3B\u4F24\u707E\u3001\u635F\u5931\u3001\u4E89\u6597\u3001\u53D7\u4F24\u3002\u5229\u4E8E\u72E9\u730E\u3001\u8FFD\u503A\u3001\u7ADE\u6280\u3001\u6267\u6CD5\u3001\u51FA\u5DEE\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u4F24\u5BB3\u3001\u635F\u574F\u3001\u6B8B\u7F3A\u3001\u6597\u4E89\u3001\u51B2\u7A81\u3001\u66B4\u529B\u3001\u7834\u635F\u3001\u8FFD\u6355\u3001\u7ADE\u4E89\u3001\u7EF4\u4FEE\u3001\u8FD0\u52A8\u3001\u6025\u901F",
        \u5929\u65F6: "\u96F7\u66B4\u3001\u72C2\u98CE\u3001\u66B4\u96E8\u3001\u5730\u9707\u3001\u96F7\u51FB\u3001\u60CA\u86F0",
        \u5730\u7406: "\u8F66\u7978\u73B0\u573A\u3001\u5DE5\u5730\u3001\u62C6\u8FC1\u533A\u3001\u533B\u9662\u6025\u8BCA\u3001\u7EF4\u4FEE\u8F66\u95F4\u3001\u6218\u573A\u3001\u8FD0\u52A8\u573A\u3001\u8F66\u7AD9",
        \u4EBA\u7269: "\u4F24\u8005\u3001\u519B\u4EBA\u3001\u5C60\u592B\u3001\u730E\u4EBA\u3001\u957F\u7537\u3001\u8FD0\u52A8\u5458\u3001\u7EF4\u4FEE\u5DE5\u3001\u5916\u79D1\u533B\u751F\u3001\u53F8\u673A",
        \u6027\u60C5: "\u597D\u52C7\u6597\u72E0\u3001\u6025\u8E81\u51B2\u52A8\u3001\u597D\u80DC\u5FC3\u5F3A\u3001\u9C81\u83BD\u76F4\u7387\u3001\u66B4\u8E81\u3001\u884C\u52A8\u8FC5\u901F",
        \u4EBA\u4F53: "\u809D\u80C6\u3001\u56DB\u80A2\u53D7\u4F24\u3001\u7B4B\u9AA8\u635F\u4F24\u3001\u624B\u811A\u3001\u5916\u4F24\u3001\u9AA8\u6298",
        \u9759\u7269: "\u5200\u5177\u3001\u5DE5\u5177\u3001\u8F66\u8F86\u3001\u6B66\u5668\u3001\u62D0\u6756\u3001\u7EF7\u5E26\u3001\u4EA4\u901A\u5DE5\u5177",
        \u8272\u5F69: "\u78A7\u7EFF\u8272\u3001\u9752\u8272",
        \u5176\u5B83: "\u4F24\u95E8\u4E3B\u635F\u4F24\u548C\u8F66\u8F86\uFF0C\u4E34\u4E4B\u6709\u4F24\u707E\u4E4B\u5FE7\u3002\u6D4B\u9A7E\u8F66\u51FA\u884C\u770B\u4F24\u95E8\u3002\u4EE3\u8868\u6253\u67B6\u3001\u8F66\u7978\u3001\u53D7\u4F24\u3001\u624B\u672F\u3001\u7EF4\u4FEE\u3001\u51FA\u5DEE\u7B49"
      }
    },
    \u675C\u95E8: {
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C\u5357",
      \u5366\u5BAB: "\u5DFD\u56DB\u5BAB",
      \u6027\u8D28: "\u4E2D",
      \u95E8\u6027: "\u675C\u95E8\u5C45\u5DFD\u56DB\u5BAB\uFF0C\u4E94\u884C\u5C5E\u6728\u3002\u5DFD\u4E3A\u98CE\u4E3A\u9690\u4E3A\u5165\uFF0C\u675C\u95E8\u5982\u95E8\u6237\u7D27\u95ED\u3001\u98CE\u4E0D\u5165\u5185\u3002\u4E3B\u9690\u85CF\u95ED\u585E\u3001\u675C\u7EDD\u4E0D\u901A\u3002\u4E0E\u5929\u8F85\u661F\u5BF9\u5E94\u3002\u5B9C\u85CF\u4E0D\u5B9C\u9732\uFF0C\u5229\u4E8E\u9690\u9041\u8EB2\u907F\u3001\u4FDD\u5B88\u79D8\u5BC6\u3001\u6F5C\u4F0F\u3002\u4F46\u85CF\u8EAB\u5229\u7528\u5F97\u5F53\u53EF\u5316\u51F6\u4E3A\u5409\u3002\u6D4B\u9003\u8DD1\u85CF\u533F\u770B\u675C\u95E8",
      \u5409\u51F6: "\u4E2D\u5E73\u4E4B\u95E8\u3002\u5229\u4E8E\u9690\u85CF\u3001\u8EB2\u907F\u3001\u4FEE\u884C\u3001\u4FDD\u5BC6\u3001\u9632\u5B88\u3001\u6F5C\u4F0F\u3002\u4E0D\u5229\u6C42\u8C0B\u51FA\u884C\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u9690\u85CF\u3001\u5835\u585E\u3001\u5C01\u95ED\u3001\u4FDD\u5BC6\u3001\u8EB2\u907F\u3001\u675C\u7EDD\u3001\u9690\u533F\u3001\u9632\u5B88\u3001\u5835\u622A\u3001\u6F5C\u4F0F\u3001\u6697\u4E2D\u3001\u5C01\u9501\u3001\u4E0D\u901A",
        \u5929\u65F6: "\u9634\u5929\u3001\u5FAE\u98CE\u3001\u8584\u96FE\u3001\u973E\u96FE\u4E0D\u5F00\u3001\u95F7\u6C14",
        \u5730\u7406: "\u5BC6\u5BA4\u3001\u5730\u4E0B\u5BA4\u3001\u9632\u7A7A\u6D1E\u3001\u76D1\u72F1\u3001\u5C71\u6D1E\u3001\u96A7\u9053\u3001\u6697\u5BA4\u3001\u85CF\u8EAB\u5904\u3001\u56FE\u4E66\u9986\u3001\u7814\u7A76\u6240",
        \u4EBA\u7269: "\u9690\u58EB\u3001\u95F4\u8C0D\u3001\u5BC6\u63A2\u3001\u6280\u672F\u4EBA\u5458\u3001\u957F\u5973\u3001\u50E7\u5C3C\u3001\u85CF\u533F\u8005\u3001\u6280\u672F\u5B85",
        \u6027\u60C5: "\u5185\u5411\u9690\u5FCD\u3001\u5584\u4E8E\u9690\u85CF\u3001\u5FC3\u601D\u7F1C\u5BC6\u3001\u4E0D\u5584\u4EA4\u9645\u3001\u6C89\u9ED8\u5BE1\u8A00\u3001\u5584\u4E8E\u4FDD\u5BC6",
        \u4EBA\u4F53: "\u547C\u5438\u9053\u6897\u963B\u3001\u80A0\u9053\u6897\u585E\u3001\u8033\u804B\u3001\u9F3B\u585E\u3001\u4FBF\u79D8",
        \u9759\u7269: "\u9501\u3001\u95E8\u6813\u3001\u4FDD\u9669\u7BB1\u3001\u5BC6\u7801\u3001\u4FE1\u5C01\u3001\u6697\u5668\u3001\u9501\u5177\u3001\u5BC6\u7801\u7BB1",
        \u8272\u5F69: "\u9752\u8272\u3001\u6DF1\u7EFF\u8272",
        \u5176\u5B83: "\u675C\u95E8\u4E3B\u95ED\u585E\u85CF\u533F\uFF0C\u4E34\u4E4B\u4FE1\u606F\u4E0D\u901A\uFF0C\u4E8B\u96BE\u6210\u3002\u5229\u4E8E\u85CF\u533F\u3001\u4FDD\u5B88\u79D8\u5BC6\u3001\u4FEE\u884C\u907F\u4E16\u3002\u6D4B\u9003\u8DD1\u770B\u675C\u95E8\u65B9\u5411"
      }
    },
    \u666F\u95E8: {
      \u4E94\u884C: "\u706B",
      \u65B9\u4F4D: "\u5357",
      \u5366\u5BAB: "\u79BB\u4E5D\u5BAB",
      \u6027\u8D28: "\u4E2D",
      \u95E8\u6027: "\u666F\u95E8\u5C45\u79BB\u4E5D\u5BAB\uFF0C\u4E94\u884C\u5C5E\u706B\u3002\u79BB\u706B\u9644\u4E3D\u3001\u666F\u95E8\u5982\u9633\u5149\u7167\u8000\u4E07\u7269\u7686\u53EF\u89C1\u3002\u4E3B\u5149\u660E\u7F8E\u4E3D\u3001\u6587\u4E66\u4FE1\u606F\u3001\u5BA3\u4F20\u5E7F\u544A\u3002\u4E0E\u5929\u82F1\u661F\u5BF9\u5E94\u3002\u5229\u4E8E\u8003\u8BD5\u6587\u4E66\u3001\u5BA3\u4F20\u9020\u52BF\u3001\u6587\u827A\u521B\u4F5C\u3002\u4F46\u666F\u95E8\u534E\u800C\u4E0D\u5B9E\uFF0C\u865A\u591A\u5B9E\u5C11\u3002\u6D4B\u8003\u8BD5\u5347\u5B66\u4EE5\u666F\u95E8\u4E3A\u91CD\u8981\u53C2\u8003",
      \u5409\u51F6: "\u4E2D\u5E73\u4E4B\u95E8\u3002\u5229\u8003\u8BD5\u3001\u6587\u4E66\u3001\u827A\u672F\u3001\u996E\u9152\u4F5C\u4E50\u3001\u53D1\u4FE1\u606F\u3002\u5FCC\u8FDC\u884C\u51FA\u884C\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5149\u660E\u3001\u7F8E\u4E3D\u3001\u6587\u4E66\u3001\u4FE1\u606F\u3001\u5BA3\u4F20\u3001\u5E7F\u544A\u3001\u88C5\u9970\u3001\u8003\u8BD5\u3001\u534E\u4E3D\u3001\u865A\u8363\u3001\u6587\u5316\u3001\u8BAF\u606F",
        \u5929\u65F6: "\u70C8\u65E5\u3001\u5F69\u971E\u3001\u8679\u5149\u3001\u6674\u7A7A\u4E07\u91CC\u3001\u4E2D\u5348\u9633\u5149\u3001\u6781\u5149",
        \u5730\u7406: "\u7F8E\u672F\u9986\u3001\u5267\u9662\u3001\u706F\u5854\u3001\u5E7F\u544A\u724C\u3001\u7E41\u534E\u5546\u4E1A\u533A\u3001\u666F\u70B9\u3001\u5C55\u89C8\u9986\u3001\u8003\u573A",
        \u4EBA\u7269: "\u6587\u4EBA\u3001\u753B\u5BB6\u3001\u6B4C\u624B\u3001\u8BB0\u8005\u3001\u4E2D\u5973\u3001\u901A\u8BAF\u5458\u3001\u8BBE\u8BA1\u5E08\u3001\u5E7F\u544A\u4EBA\u3001\u7F51\u7EA2\u3001\u8003\u751F",
        \u6027\u60C5: "\u70ED\u60C5\u5F00\u6717\u3001\u8FFD\u6C42\u7F8E\u611F\u3001\u5584\u4E8E\u8868\u8FBE\u3001\u865A\u8363\u6D6E\u534E\u3001\u6CE8\u91CD\u5916\u8868\u3001\u6587\u91C7\u98DE\u626C",
        \u4EBA\u4F53: "\u5FC3\u810F\u3001\u773C\u775B\u3001\u8840\u6DB2\u5FAA\u73AF\u3001\u89C6\u529B",
        \u9759\u7269: "\u6587\u4E66\u3001\u8BC1\u4EF6\u3001\u4FE1\u4EF6\u3001\u5E7F\u544A\u3001\u753B\u4F5C\u3001\u706F\u5177\u3001\u5C4F\u5E55\u3001\u7535\u89C6\u3001\u8BD5\u5377",
        \u8272\u5F69: "\u7EA2\u8272\u3001\u7D2B\u8272\u3001\u6A59\u8272",
        \u5176\u5B83: "\u666F\u95E8\u4E3B\u6587\u4E66\u4FE1\u606F\uFF0C\u4E34\u4E4B\u6709\u6D88\u606F\u4F20\u8FBE\u3002\u5229\u4E8E\u8003\u8BD5\u3001\u53D1\u6587\u7AE0\u3001\u5BA3\u4F20\u63A8\u5E7F\u3002\u4EE3\u8868\u6587\u5316\u3001\u6D88\u606F\u3001\u4FE1\u4EF6\u3001\u8003\u8BD5\u6210\u7EE9\u7B49"
      }
    },
    \u6B7B\u95E8: {
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u897F\u5357",
      \u5366\u5BAB: "\u5764\u4E8C\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u95E8\u6027: "\u6B7B\u95E8\u5C45\u5764\u4E8C\u5BAB\uFF0C\u4E94\u884C\u5C5E\u571F\u3002\u5764\u4E3A\u5730\u4E3A\u6BCD\u4E3A\u987A\uFF0C\u4F46\u6B7B\u95E8\u8C61\u5F81\u4E07\u7269\u5F52\u4E8E\u5927\u5730\u3001\u4E00\u5207\u7EC8\u7ED3\u3002\u4E3B\u6B7B\u4EA1\u51CB\u96F6\u3001\u4E07\u7269\u67AF\u7AED\u3002\u4E0E\u5929\u82AE\u661F\u5BF9\u5E94\u3002\u6700\u5FCC\u7528\u4E8E\u6D3B\u4EBA\u4E4B\u4E8B\uFF0C\u4F46\u5229\u4E8E\u5904\u7406\u7ED3\u675F\u3001\u544A\u522B\u3001\u4E27\u846C\u3001\u884C\u5211\u3001\u6C38\u8BC0\u3002\u6D4B\u9634\u5B85\u98CE\u6C34\u4EE5\u6B7B\u95E8\u4E3A\u7528",
      \u5409\u51F6: "\u51F6\u95E8\u3002\u4E3B\u6B7B\u4EA1\u3001\u505C\u6EDE\u3001\u7EC8\u7ED3\u3002\u5229\u4E8E\u4E27\u846C\u3001\u9493\u9C7C\u3001\u6355\u730E\u3001\u4E86\u7ED3\u65E7\u4E8B\u3001\u884C\u5211\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6B7B\u4EA1\u3001\u7ED3\u675F\u3001\u505C\u6B62\u3001\u65AD\u7EDD\u3001\u6D88\u4EA1\u3001\u4E86\u7ED3\u3001\u51CB\u96F6\u3001\u7EC8\u6B62\u3001\u51B7\u6F20\u3001\u9EBB\u6728\u3001\u7EDD\u75C7\u3001\u6C38\u8BC0",
        \u5929\u65F6: "\u9634\u6C89\u3001\u9177\u6691\u3001\u95F7\u70ED\u65E0\u98CE\u3001\u67AF\u840E\u5B63\u8282\u3001\u4E07\u7269\u51CB\u96F6",
        \u5730\u7406: "\u575F\u5893\u3001\u6BA1\u4EEA\u9986\u3001\u5E9F\u589F\u3001\u8352\u5730\u3001\u505C\u5C38\u623F\u3001\u5783\u573E\u573A\u3001\u65E7\u5C4B\u3001\u5893\u5730\u3001\u9675\u56ED",
        \u4EBA\u7269: "\u6B7B\u8005\u3001\u4E27\u5BB6\u3001\u6BA1\u4EEA\u5DE5\u4F5C\u8005\u3001\u8001\u5987\u3001\u7EDD\u671B\u8005\u3001\u9000\u51FA\u8005\u3001\u98CE\u6C34\u5E08",
        \u6027\u60C5: "\u6D88\u6781\u88AB\u52A8\u3001\u56FA\u6267\u4FDD\u5B88\u3001\u4E0D\u601D\u8FDB\u53D6\u3001\u7F3A\u4E4F\u6D3B\u529B\u3001\u51B7\u6F20\u65E0\u60C5\u3001\u4E86\u65E0\u751F\u6C14",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u8179\u90E8\u3001\u80BF\u7624\u3001\u574F\u6B7B\u7EC4\u7EC7\u3001\u4E0D\u6CBB\u4E4B\u75C7\u3001\u7EDD\u75C7",
        \u9759\u7269: "\u68FA\u6750\u3001\u5BFF\u8863\u3001\u796D\u54C1\u3001\u8352\u5E9F\u7269\u54C1\u3001\u65E7\u8D27\u3001\u5893\u7891",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272\u3001\u6697\u8272",
        \u5176\u5B83: "\u6B7B\u95E8\u4E3B\u6B7B\u7EDD\uFF0C\u4E34\u4E4B\u8BF8\u4E8B\u4E0D\u5229\u3002\u6D4B\u75C5\u51F6\uFF0C\u6D4B\u4E8B\u96BE\u6210\u3002\u4F46\u5229\u4E8E\u4E86\u7ED3\u65E7\u503A\u3001\u7ED3\u675F\u5173\u7CFB\u3001\u5904\u7406\u540E\u4E8B\u3001\u9009\u9634\u5B85"
      }
    },
    \u60CA\u95E8: {
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F",
      \u5366\u5BAB: "\u5151\u4E03\u5BAB",
      \u6027\u8D28: "\u51F6",
      \u95E8\u6027: "\u60CA\u95E8\u5C45\u5151\u4E03\u5BAB\uFF0C\u4E94\u884C\u5C5E\u91D1\u3002\u5151\u4E3A\u53E3\u4E3A\u6CFD\u4E3A\u60A6\uFF0C\u60CA\u95E8\u5982\u53E3\u51FA\u60CA\u4EBA\u4E4B\u8BED\u3001\u4EE4\u4EBA\u80C6\u5BD2\u3002\u4E3B\u60CA\u6050\u4E0D\u5B89\u3001\u53E3\u820C\u662F\u975E\u3001\u5B98\u8BBC\u8BC9\u8BBC\u3002\u4E0E\u5929\u67F1\u661F\u5BF9\u5E94\u3002\u5B9C\u6597\u8BBC\u5B98\u904F\u90AA\uFF0C\u641C\u6355\u76D7\u8D3C\u3001\u8BBE\u4F0F\u5E03\u5175\u3001\u8D4C\u535A\u6E38\u620F\u3002\u5176\u4F59\u8BF8\u4E8B\u4E0D\u5229\u3002\u6D4B\u5B98\u53F8\u8BC9\u8BBC\u4EE5\u60CA\u95E8\u4E3A\u91CD\u8981\u53C2\u8003",
      \u5409\u51F6: "\u51F6\u95E8\u3002\u4E3B\u60CA\u5413\u3001\u5B98\u975E\u3001\u53E3\u820C\u3002\u5229\u4E8E\u8BBC\u8BC9\u3001\u5E03\u9053\u3001\u6CD5\u5F8B\u8C03\u89E3\u3001\u641C\u6355\u3002",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u60CA\u6050\u3001\u5947\u602A\u3001\u523A\u6FC0\u3001\u5403\u60CA\u3001\u8BBD\u523A\u3001\u60CA\u9B42\u3001\u6050\u614C\u3001\u58F0\u97F3\u3001\u5B98\u975E\u3001\u53E3\u820C\u662F\u975E\u3001\u6096\u9006\u3001\u97F3\u4E50\u3001\u54CD\u58F0\u3001\u8BC9\u8BBC",
        \u5929\u65F6: "\u72C2\u98CE\u66B4\u96E8\u3001\u79CB\u98CE\u3001\u5929\u6C14\u7A81\u53D8\u3001\u51C9\u723D\u3001\u971C\u3001\u96F7\u9E23",
        \u5730\u7406: "\u6E56\u6CCA\u3001\u6CBC\u6CFD\u3001\u6C34\u5E93\u3001\u95F9\u5E02\u3001\u6B4C\u5385\u3001\u5A31\u4E50\u573A\u6240\u3001\u7403\u573A\u3001\u6F14\u64AD\u5385\u3001\u6CD5\u9662\u3001\u5F8B\u5E08\u4E8B\u52A1\u6240",
        \u4EBA\u7269: "\u5F8B\u5E08\u3001\u6B4C\u661F\u3001\u7EAA\u68C0\u76D1\u5BDF\u4EBA\u5458\u3001\u519B\u4EBA\u3001\u5916\u4EA4\u5B98\u3001\u7259\u79D1\u533B\u751F\u3001\u6CD5\u5B98\u3001\u68C0\u5BDF\u5B98",
        \u6027\u60C5: "\u80FD\u8BF4\u4F1A\u9053\u3001\u60CA\u6050\u4E0D\u5B89\u3001\u62C5\u60CA\u53D7\u6015\u3001\u5FC3\u4E8B\u91CD\u91CD\u3001\u5FC3\u60CA\u80C6\u8DF3\u3001\u5584\u4E8E\u96C4\u8FA9",
        \u5F62\u6001: "\u9762\u767D\u97F3\u54CD\u3001\u53E3\u9F7F\u4F36\u4FD0\u3001\u795E\u8272\u60CA\u60F6",
        \u4EBA\u4F53: "\u5589\u5499\u3001\u58F0\u5E26\u3001\u7259\u9F7F\u3001\u80BA\u90E8\u3001\u6C14\u7BA1\u3001\u53E3\u8154\u3001\u820C",
        \u9759\u7269: "\u949F\u94C3\u3001\u94C1\u5668\u3001\u95F9\u949F\u3001\u7535\u8BDD\u3001\u4E50\u5668\u3001\u97AD\u70AE\u3001\u8B66\u62A5\u5668\u3001\u6CD5\u69CC",
        \u8272\u5F69: "\u767D\u8272\u3001\u91D1\u8272\u3001\u94F6\u767D\u8272",
        \u5176\u5B83: "\u60CA\u95E8\u4E3B\u53E3\u820C\u5B98\u8BBC\uFF0C\u4E34\u4E4B\u4E3B\u6709\u60CA\u6050\u5B98\u975E\u3002\u4EE3\u8868\u5B98\u53F8\u3001\u8BC9\u8BBC\u3001\u8FA9\u8BBA\u3001\u53D7\u60CA\u3001\u610F\u5916\u3001\u88AB\u8D28\u8BE2\u7B49"
      }
    }
  };

  // src/data/ba_shen.json
  var ba_shen_default = {
    \u503C\u7B26: {
      \u6027\u8D28: "\u5927\u5409",
      \u795E\u6027: "\u503C\u7B26\u4E3A\u8BF8\u795E\u4E4B\u9996\uFF0C\u81F3\u5C0A\u81F3\u8D35\u3002\u503C\u7B26\u662F\u5F53\u503C\u7684\u7532\u6240\u9041\u7684\u516D\u4EEA\u5BF9\u5E94\u7684\u5929\u76D8\u661F\uFF0C\u4EE3\u8868\u6700\u5C0A\u8D35\u7684\u529B\u91CF\u3002\u5728\u5947\u95E8\u4E2D\u503C\u7B26\u968F\u5929\u76D8\u8F6C\u52A8\uFF0C\u4E3A\u4E00\u5C40\u4E4B\u4E3B\u3002\u503C\u7B26\u4E34\u4E4B\u767E\u4E8B\u7686\u5409\uFF0C\u51F6\u683C\u9022\u503C\u7B26\u4E5F\u80FD\u51CF\u51F6\u3002\u4E3A\u6700\u5927\u7684\u8D35\u4EBA\u3001\u9760\u5C71\u3002\u4EE3\u8868\u9886\u5BFC\u7684\u6001\u5EA6\u548C\u610F\u5411",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6743\u5A01\u3001\u5C0A\u8D35\u3001\u4FE1\u7528\u3001\u6B63\u4E49\u3001\u9886\u5BFC\u3001\u8D35\u4EBA\u3001\u4FDD\u62A4\u3001\u4FE1\u4EFB\u3001\u6276\u6301\u3001\u6B63\u7EDF\u3001\u6700\u9AD8\u3001\u6838\u5FC3\u3001\u9760\u5C71\u3001\u5B98\u5370",
        \u5929\u65F6: "\u6674\u6717\u3001\u9633\u5149\u666E\u7167\u3001\u98CE\u548C\u65E5\u4E3D\u3001\u4E07\u91CC\u65E0\u4E91",
        \u5730\u7406: "\u653F\u5E9C\u673A\u5173\u3001\u9996\u957F\u529E\u516C\u5BA4\u3001\u94F6\u884C\u3001\u91D1\u878D\u4E2D\u5FC3\u3001\u6743\u529B\u4E2D\u67A2\u3001\u603B\u88C1\u5BA4",
        \u4EBA\u7269: "\u8D35\u4EBA\u3001\u9886\u5BFC\u3001\u5C0A\u957F\u3001\u4E0A\u7EA7\u3001\u8001\u677F\u3001\u603B\u88C1\u3001\u5FB7\u9AD8\u671B\u91CD\u4E4B\u4EBA\u3001\u6700\u9AD8\u9886\u5BFC\u3001\u6069\u4EBA",
        \u6027\u60C5: "\u5A01\u4E25\u5C0A\u8D35\u3001\u6B63\u76F4\u516C\u6B63\u3001\u6709\u6743\u5A01\u3001\u8BB2\u4FE1\u7528\u3001\u5149\u660E\u78CA\u843D\u3001\u503C\u5F97\u4FE1\u8D56",
        \u4EBA\u4F53: "\u5934\u90E8\u3001\u5FC3\u810F\u3001\u6574\u4F53\u7CBE\u6C14\u795E",
        \u9759\u7269: "\u5370\u7AE0\u3001\u65D7\u5E1C\u3001\u8BC1\u4E66\u3001\u5956\u676F\u3001\u91D1\u5668\u3001\u52CB\u7AE0\u3001\u6743\u6756\u3001\u56FD\u65D7",
        \u8272\u5F69: "\u91D1\u9EC4\u8272\u3001\u7D2B\u8272",
        \u5176\u5B83: "\u503C\u7B26\u4E34\u4E4B\u8BF8\u4E8B\u5927\u5409\uFF0C\u6709\u8D35\u4EBA\u6276\u52A9\u3002\u5373\u4FBF\u51F6\u683C\u9022\u503C\u7B26\u4EA6\u80FD\u51CF\u51F6\u3002\u4EE3\u8868\u6B63\u4E49\u3001\u6743\u529B\u3001\u6838\u5FC3\u3001\u9886\u5BFC\u610F\u5411\u3001\u56FD\u5BB6\u884C\u4E3A\u7B49"
      }
    },
    \u817E\u86C7: {
      \u6027\u8D28: "\u51F6",
      \u795E\u6027: "\u817E\u86C7\u4E3B\u865A\u60CA\u602A\u5F02\u3001\u60CA\u6050\u4E0D\u5B89\u3002\u6027\u865A\u8BC8\u591A\u53D8\u5982\u86C7\u822C\u7F20\u7ED5\u3002\u817E\u86C7\u4E94\u884C\u5C5E\u706B\uFF08\u4E01\u706B\u5BC4\u751F\uFF09\uFF0C\u5F62\u4F53\u5982\u86C7\u5584\u7F20\u7ED5\uFF0C\u53C8\u80FD\u817E\u98DE\u53D8\u5316\u3002\u5728\u5947\u95E8\u4E2D\u4EE3\u8868\u4E0D\u771F\u5B9E\u7684\u4FE1\u606F\u3001\u865A\u5047\u7684\u8868\u8C61\u3001\u602A\u5F02\u7684\u73B0\u8C61\u3002\u9022\u4E4B\u591A\u865A\u60CA\u3001\u602A\u68A6\u3001\u5669\u8017\u3001\u60CA\u6050\u3001\u7F20\u8EAB\u4E4B\u4E8B",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u865A\u60CA\u3001\u602A\u5F02\u3001\u7EA0\u7F20\u3001\u6050\u60E7\u3001\u5669\u68A6\u3001\u5E7B\u89C9\u3001\u53D8\u5316\u65E0\u5E38\u3001\u6346\u7ED1\u3001\u7F20\u7ED5\u3001\u5F2F\u66F2\u3001\u865A\u5047\u3001\u7075\u5F02\u3001\u60CA\u609A\u3001\u8BE1\u5F02",
        \u5929\u65F6: "\u95EA\u7535\u3001\u9634\u68EE\u5929\u6C14\u3001\u602A\u5F02\u5929\u8C61\u3001\u96FE\u8499\u8499\u3001\u706B\u70E7\u4E91",
        \u5730\u7406: "\u602A\u5F02\u4E4B\u5904\u3001\u5F2F\u66F2\u5C0F\u9053\u3001\u86C7\u7A74\u3001\u8FF7\u5BAB\u3001\u53E4\u602A\u5EFA\u7B51\u3001\u7075\u5F02\u573A\u6240\u3001\u5F2F\u8DEF",
        \u4EBA\u7269: "\u602A\u5F02\u4E4B\u4EBA\u3001\u865A\u4F2A\u8005\u3001\u7CBE\u795E\u75C5\u60A3\u8005\u3001\u9A97\u5B50\u3001\u5DEB\u5E08\u3001\u505A\u68A6\u8005\u3001\u901A\u7075\u8005\u3001\u5FC3\u7406\u53D8\u6001\u8005",
        \u6027\u60C5: "\u865A\u4F2A\u591A\u53D8\u3001\u5584\u4E8E\u7EA0\u7F20\u3001\u591A\u7591\u591A\u8651\u3001\u5FC3\u795E\u4E0D\u5B81\u3001\u6050\u60E7\u4E0D\u5B89\u3001\u53D8\u5E7B\u65E0\u5E38\u3001\u60CA\u6050\u3001\u5584\u4F2A\u88C5",
        \u5F62\u6001: "\u5F2F\u66F2\u86C7\u5F62\u3001\u8EAB\u6750\u4FEE\u957F\u3001\u884C\u4E3A\u8BE1\u5F02\u3001\u9762\u8272\u9752\u6697",
        \u4EBA\u4F53: "\u5FC3\u8840\u7BA1\u7CFB\u7EDF\u3001\u795E\u7ECF\u8870\u5F31\u3001\u5931\u7720\u591A\u68A6\u3001\u7CBE\u795E\u75BE\u75C5\u3001\u86C7\u54AC\u4F24\u3001\u7F20\u7ED5\u4F24",
        \u9759\u7269: "\u7EF3\u7D22\u3001\u86C7\u5F62\u7269\u54C1\u3001\u7F20\u7ED5\u7269\u3001\u5F2F\u66F2\u5668\u5177\u3001\u7EF3\u7ED3\u3001\u9501\u94FE",
        \u8272\u5F69: "\u9ED1\u9EC4\u76F8\u95F4\u3001\u6697\u7EA2\u8272",
        \u5176\u5B83: "\u817E\u86C7\u4E3B\u865A\u60CA\u602A\u5F02\uFF0C\u4E34\u4E4B\u591A\u68A6\u591A\u7591\u3002\u4EE3\u8868\u60CA\u6050\u3001\u602A\u4E8B\u3001\u7F20\u7EF5\u3001\u865A\u5047\u4FE1\u606F\u3001\u7CBE\u795E\u95EE\u9898\u7B49\u3002\u51E1\u4E8B\u4E0D\u5FC5\u592A\u62C5\u5FC3\uFF0C\u56E0\u817E\u86C7\u591A\u4E3A\u865A\u60CA"
      }
    },
    \u592A\u9634: {
      \u6027\u8D28: "\u5409",
      \u795E\u6027: "\u592A\u9634\u5C5E\u897F\u65B9\u8F9B\u91D1\u4E4B\u6C14\uFF0C\u4E3A\u9634\u4F51\u4E4B\u795E\u3002\u6027\u9634\u533F\u6697\u6627\uFF0C\u592A\u9634\u4E4B\u65B9\u53EF\u4EE5\u85CF\u5F62\u3001\u907F\u96BE\u3002\u6240\u4E34\u4E4B\u5BAB\uFF0C\u4E3B\u6709\u9634\u79C1\u4E4B\u4E8B\uFF0C\u5987\u5973\u4E4B\u975E\u3002\u76F8\u751F\u8005\u5409\uFF0C\u751F\u5408\u8005\u4E3B\u5F97\u9634\u4EBA\u4E4B\u5229\uFF0C\u76F8\u514B\u8005\u4E3B\u6709\u9634\u4EBA\u4E4B\u5BB3\u4E5F\u3002\u5728\u5947\u95E8\u4E2D\u4EE3\u8868\u6697\u4E2D\u5E2E\u52A9\u7684\u8D35\u4EBA\uFF08\u5F80\u5F80\u662F\u5973\u6027\uFF09\uFF0C\u4E5F\u4EE3\u8868\u9634\u79C1\u6697\u6627\u4E4B\u4E8B",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u62A4\u4F51\u3001\u9690\u9041\u3001\u907F\u533F\u3001\u559C\u5E86\u3001\u8D1E\u7965\u3001\u6DEB\u4E71\u3001\u9634\u79C1\u3001\u9690\u79C1\u3001\u5BC6\u8C0B\u3001\u9547\u5BC6\u3001\u8BC5\u5492\u3001\u54ED\u6CE3\u3001\u5FE7\u6101\u3001\u6B3A\u8BC8\u3001\u53E3\u820C\u3001\u79C1\u901A\u3001\u906E\u76D6\u3001\u6697\u5904",
        \u5929\u65F6: "\u6708\u4EAE\u3001\u4E91\u96FE\u3001\u971C\u96EA\u3001\u51B0\u51BB\u3001\u9634\u4E91\u3001\u5BD2\u51B7\u3001\u51AC\u5929\u3001\u9732\u971C\u7B49",
        \u5730\u7406: "\u9634\u95F4\u3001\u6D1E\u7A74\u3001\u77F3\u5934\u3001\u60AC\u5D16\u3001\u4F5B\u5BFA\u3001\u5C71\u7684\u9634\u9762\u3001\u6697\u5BA4\u3001\u5730\u4E0B\u5BA4\u3001\u6F6E\u6E7F\u7684\u5730\u65B9\u3001\u5395\u6240\u3001\u6D17\u624B\u95F4\u3001\u9152\u574A\u7B49",
        \u4EBA\u7269: "\u9AD8\u5B98\u3001\u6587\u4EBA\u3001\u7B2C\u4E09\u8005\u3001\u5077\u60C5\u8005\u3001\u79C1\u901A\u8005\u3001\u5C11\u5973\u3001\u62A4\u58EB\u3001\u753B\u5BB6\u3001\u5A92\u4EBA\u3001\u5730\u4E0B\u5DE5\u4F5C\u8005\u3001\u6697\u4E2D\u6D41\u6CEA\u8005\u7B49",
        \u5F62\u6001: "\u8138\u8272\u767D\u51C0\u3001\u53E3\u4F3C\u6A31\u6843\u3001\u9F3B\u5B50\u633A\u76F4\u3001\u8EAB\u767D\u5982\u7389\u3001\u56DB\u6307\u5982\u8471\u7B49",
        \u6027\u60C5: "\u54C1\u8D28\u5FE0\u8BDA\u3001\u6B63\u76F4\u6177\u6168\u3001\u52A9\u4EBA\u4E3A\u4E50\u3001\u6DF1\u8C0B\u8FDC\u8651\u3001\u5185\u5FC3\u9634\u533F\u6697\u6627",
        \u4EBA\u4F53: "\u80BA\u3001\u813E\u3001\u76AE\u80A4\u3001\u79C1\u5904\u3001\u80CE\u513F\u3001\u53E3\u9F3B\u3001\u9AA8\u8D28\u758F\u677E\u3001\u76AE\u80A4\u75C5\u3001\u6027\u75C5\u7B49",
        \u9759\u7269: "\u96D5\u523B\u54C1\u3001\u91D1\u94F6\u5668\u3001\u7FBD\u6BDB\u3001\u5B57\u8FF9\u3001\u7559\u4E0B\u75D5\u8FF9\u3001\u5B57\u753B\u3001\u94DC\u5668\u3001\u9152\u3001\u8D48\u7269\u7B49",
        \u8272\u5F69: "\u767D\u8272",
        \u5176\u5B83: "\u6697\u4E2D\u6709\u8D35\u4EBA\u6276\u52A9\uFF08\u5E38\u4E3A\u5973\u6027\uFF09\uFF0C\u4E5F\u4EE3\u8868\u9634\u9669\u6BD2\u8FA3\u3002\u6027\u683C\u4E0A\u559C\u9634\u533F\u6697\u6627\uFF0C\u7231\u9759\u4E0D\u7231\u52A8\u3002\u5728\u5947\u95E8\u4E2D\u592A\u9634\u65B9\u4F4D\u5229\u4E8E\u85CF\u533F\u907F\u96BE\uFF0C\u51E1\u4E8B\u8D70\u592A\u9634\u65B9\u4F4D\u6709\u6697\u4E2D\u4FDD\u62A4"
      }
    },
    \u516D\u5408: {
      \u6027\u8D28: "\u5409",
      \u795E\u6027: "\u516D\u5408\u4E3B\u548C\u5408\u4F1A\u805A\u3001\u5A5A\u59FB\u5A92\u4ECB\u3002\u516D\u5408\u4E94\u884C\u5C5E\u6728\uFF08\u4E59\u6728\uFF09\uFF0C\u6027\u8D28\u67D4\u548C\u5584\u826F\u3002\u5728\u5947\u95E8\u4E2D\u4EE3\u8868\u4E00\u5207\u5408\u4F5C\u3001\u8054\u59FB\u3001\u4EA4\u6613\u4E4B\u4E8B\u3002\u516D\u5408\u8C61\u5F81\u5929\u5730\u4EBA\u548C\u8C10\u7EDF\u4E00\u3001\u9634\u9633\u4EA4\u5408\u3002\u5229\u4E8E\u5A5A\u5AC1\u3001\u5408\u4F5C\u3001\u8C08\u5224\u3001\u4EA4\u6613\u3001\u7B7E\u7EA6\u7B49\u4E00\u5207\u9700\u8981\u6C9F\u901A\u534F\u5546\u4E4B\u4E8B",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u548C\u5408\u3001\u8054\u59FB\u3001\u5408\u4F5C\u3001\u7F14\u7EA6\u3001\u4EA4\u6613\u3001\u7275\u7EBF\u3001\u8C03\u548C\u3001\u56E2\u805A\u3001\u559C\u5E86\u3001\u5A5A\u5AC1\u3001\u751F\u610F\u3001\u8C08\u5224\u3001\u59FB\u7F18\u3001\u7B7E\u7EA6",
        \u5929\u65F6: "\u6625\u548C\u666F\u660E\u3001\u98CE\u548C\u65E5\u4E3D\u3001\u7965\u4E91\u3001\u6625\u5929\u3001\u6E29\u6696\u5B9C\u4EBA",
        \u5730\u7406: "\u5A5A\u5E86\u573A\u6240\u3001\u4EA4\u6613\u5E02\u573A\u3001\u4F1A\u8BAE\u5BA4\u3001\u5BB4\u4F1A\u5385\u3001\u4E2D\u4ECB\u673A\u6784\u3001\u5A5A\u793C\u6559\u5802\u3001\u7B7E\u7EA6\u573A\u6240",
        \u4EBA\u7269: "\u5A92\u4EBA\u3001\u4E2D\u95F4\u4EBA\u3001\u5408\u4F19\u4EBA\u3001\u5A5A\u59FB\u4ECB\u7ECD\u4EBA\u3001\u7ECF\u7EAA\u4EBA\u3001\u516C\u5173\u3001\u5546\u4EBA\u3001\u5916\u4EA4\u5B98\u3001\u7FFB\u8BD1",
        \u6027\u60C5: "\u548C\u6C14\u751F\u8D22\u3001\u5584\u4E8E\u4EA4\u9645\u3001\u559C\u597D\u8C03\u548C\u3001\u4EBA\u7F18\u597D\u3001\u5584\u89E3\u4EBA\u610F\u3001\u901A\u60C5\u8FBE\u7406\u3001\u6E29\u6587\u5C14\u96C5",
        \u4EBA\u4F53: "\u751F\u6B96\u7CFB\u7EDF\u3001\u809D\u80C6\u3001\u7B4B\u8109",
        \u9759\u7269: "\u5A5A\u4E66\u3001\u5408\u540C\u3001\u8BF7\u67EC\u3001\u793C\u54C1\u3001\u559C\u7CD6\u3001\u6212\u6307\u3001\u5BF9\u8054\u3001\u53CC\u4EFD\u7269\u54C1",
        \u8272\u5F69: "\u7EFF\u8272\u3001\u9752\u8272\u3001\u78A7\u8272",
        \u5176\u5B83: "\u516D\u5408\u4E3B\u548C\u5408\uFF0C\u4E34\u4E4B\u5229\u4E8E\u5A5A\u59FB\u3001\u5408\u4F5C\u3001\u4EA4\u6613\u7B49\u3002\u4EE3\u8868\u56E2\u805A\u3001\u548C\u89E3\u3001\u8054\u76DF\u3002\u51E1\u6D4B\u5A5A\u59FB\u611F\u60C5\u4EE5\u516D\u5408\u4E3A\u91CD\u8981\u53C2\u8003"
      }
    },
    \u767D\u864E: {
      \u6027\u8D28: "\u51F6",
      \u795E\u6027: "\u767D\u864E\u4E3B\u5200\u5175\u8840\u5149\u3001\u51F6\u9669\u66B4\u529B\u3002\u767D\u864E\u4E94\u884C\u5C5E\u91D1\uFF08\u5E9A\u91D1\uFF09\uFF0C\u6027\u672C\u51F6\u731B\u6B8B\u66B4\uFF0C\u4E3B\u6740\u4F10\u5211\u7F5A\u3002\u5728\u9633\u9041\u4E2D\u5C45\u7B2C\u4E94\u4F4D\u3002\u767D\u864E\u51FA\u6CA1\u5FC5\u6709\u51F6\u4E8B\uFF0C\u4E3B\u6D41\u8840\u53D7\u4F24\u3001\u8840\u5149\u4E4B\u707E\u3002\u5728\u5947\u95E8\u4E2D\u767D\u864E\u4EE3\u8868\u516C\u68C0\u6CD5\u529B\u91CF\u3001\u624B\u672F\u5200\u3001\u66B4\u529B\u4E8B\u4EF6\u3002\u9634\u9041\u65F6\u767D\u864E\u4F4D\u7531\u52FE\u9648\u66FF\u4EE3",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u8840\u5149\u3001\u5200\u5175\u3001\u66B4\u529B\u3001\u6740\u4F10\u3001\u5211\u7F5A\u3001\u624B\u672F\u3001\u8F66\u7978\u3001\u6253\u67B6\u3001\u6050\u6016\u3001\u51F6\u9669\u3001\u6B7B\u4EA1\u3001\u4E27\u846C",
        \u5929\u65F6: "\u66B4\u98CE\u9AA4\u96E8\u3001\u51B0\u96F9\u3001\u5929\u707E\u3001\u6C99\u5C18\u66B4",
        \u5730\u7406: "\u6218\u573A\u3001\u5211\u573A\u3001\u5C60\u5BB0\u573A\u3001\u624B\u672F\u5BA4\u3001\u4E8B\u6545\u73B0\u573A\u3001\u6BA1\u4EEA\u9986\u3001\u516C\u5B89\u5C40\u3001\u6CD5\u9662",
        \u4EBA\u7269: "\u519B\u4EBA\u3001\u8B66\u5BDF\u3001\u5C60\u592B\u3001\u51F6\u624B\u3001\u5916\u79D1\u533B\u751F\u3001\u6B66\u672F\u5BB6\u3001\u6253\u624B\u3001\u52AB\u532A\u3001\u6267\u6CD5\u8005",
        \u6027\u60C5: "\u51F6\u731B\u66B4\u70C8\u3001\u6740\u4F10\u679C\u65AD\u3001\u66B4\u529B\u503E\u5411\u3001\u521A\u786C\u65E0\u60C5\u3001\u55DC\u8840\u597D\u6597",
        \u5F62\u6001: "\u9762\u767D\u6709\u5A01\u3001\u76EE\u5149\u51F6\u5389\u3001\u4F53\u683C\u58EE\u7855",
        \u4EBA\u4F53: "\u9AA8\u6298\u3001\u5200\u4F24\u3001\u624B\u672F\u5207\u53E3\u3001\u5916\u4F24\u3001\u6D41\u8840\u3001\u91D1\u5C5E\u4F24",
        \u9759\u7269: "\u5200\u5251\u3001\u6B66\u5668\u3001\u624B\u672F\u5200\u3001\u94C1\u5668\u3001\u767D\u8272\u91D1\u5C5E\u7269\u3001\u8B66\u68B0\u3001\u624B\u94D0",
        \u8272\u5F69: "\u767D\u8272\u3001\u8840\u7EA2\u8272",
        \u5176\u5B83: "\u767D\u864E\u4E3B\u51F6\u66B4\uFF0C\u4E34\u4E4B\u4E3B\u8840\u5149\u4E4B\u707E\u3001\u624B\u672F\u5200\u4F24\u3002\u4EE3\u8868\u6218\u4E89\u3001\u66B4\u529B\u3001\u6B7B\u4EA1\u3001\u4E27\u4E8B\u3002\u4F46\u5229\u4E8E\u6267\u6CD5\u3001\u624B\u672F\u3001\u6253\u51FB\u72AF\u7F6A\u3002\u9634\u9041\u65F6\u7531\u52FE\u9648\u66FF\u4EE3"
      }
    },
    \u7384\u6B66: {
      \u6027\u8D28: "\u51F6",
      \u795E\u6027: "\u7384\u6B66\u4E3B\u76D7\u8D3C\u6697\u6627\u3001\u6B3A\u8BC8\u865A\u4F2A\u3002\u7384\u6B66\u4E94\u884C\u5C5E\u6C34\uFF08\u7678\u6C34\uFF09\uFF0C\u6027\u9634\u6697\u72E1\u8BC8\u3002\u5728\u9633\u9041\u4E2D\u5C45\u7B2C\u516D\u4F4D\u3002\u5584\u4E8E\u5077\u76D7\u6B3A\u9A97\u3001\u6697\u4E2D\u884C\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u4EE3\u8868\u76D7\u8D3C\u3001\u9A97\u5B50\u3001\u79C1\u60C5\u3001\u6697\u4E8B\u3002\u51E1\u6D4B\u5931\u7269\u4EE5\u7384\u6B66\u843D\u5BAB\u770B\u5C0F\u5077\u65B9\u5411\u3002\u9634\u9041\u65F6\u7384\u6B66\u4F4D\u7531\u6731\u96C0\u66FF\u4EE3",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u76D7\u7A83\u3001\u6B3A\u9A97\u3001\u8D70\u79C1\u3001\u5077\u60C5\u3001\u6697\u5BB3\u3001\u5931\u7269\u3001\u8BC8\u9A97\u3001\u80CC\u53DB\u3001\u9634\u8C0B\u3001\u6697\u4E2D\u884C\u4E8B\u3001\u6843\u8272\u4E8B\u4EF6",
        \u5929\u65F6: "\u66B4\u96E8\u3001\u9ED1\u591C\u3001\u4F38\u624B\u4E0D\u89C1\u4E94\u6307\u3001\u51B0\u5929\u96EA\u5730\u3001\u5927\u96FE",
        \u5730\u7406: "\u9ED1\u6697\u4E4B\u5904\u3001\u8D4C\u573A\u3001\u9ED1\u5E02\u3001\u5730\u4E0B\u94B1\u5E84\u3001\u6697\u5DF7\u3001\u76D7\u7A9F\u3001\u5A31\u4E50\u573A\u6240\u3001\u7537\u6B22\u5973\u7231\u4E4B\u6240",
        \u4EBA\u7269: "\u5C0F\u5077\u3001\u9A97\u5B50\u3001\u5978\u7EC6\u3001\u6697\u604B\u8005\u3001\u95F4\u8C0D\u3001\u9ED1\u5BA2\u3001\u8D70\u79C1\u8005\u3001\u60C5\u4EBA\u3001\u79C1\u901A\u8005",
        \u6027\u60C5: "\u72E1\u733E\u5978\u8BC8\u3001\u5077\u5077\u6478\u6478\u3001\u5584\u4E8E\u4F2A\u88C5\u3001\u4E0D\u5149\u660E\u78CA\u843D\u3001\u9634\u9669\u3001\u5584\u4E8E\u6B3A\u9A97",
        \u4EBA\u4F53: "\u80BE\u810F\u3001\u6CCC\u5C3F\u7CFB\u7EDF\u3001\u6027\u75C5\u3001\u751F\u6B96\u7CFB\u7EDF",
        \u9759\u7269: "\u9501\u5177\u3001\u6697\u5668\u3001\u5077\u7A83\u5DE5\u5177\u3001\u8D5D\u54C1\u3001\u5047\u8D27\u3001\u5192\u724C\u8D27",
        \u8272\u5F69: "\u9ED1\u8272\u3001\u6DF1\u8272",
        \u5176\u5B83: "\u7384\u6B66\u4E3B\u76D7\u8D3C\u79C1\u60C5\uFF0C\u4E34\u4E4B\u4E3B\u5931\u7269\u96BE\u5BFB\u3001\u88AB\u9A97\u53D7\u5BB3\u3002\u6D4B\u5931\u7A83\u770B\u7384\u6B66\uFF0C\u4E5F\u4EE3\u8868\u5077\u60C5\u3001\u79C1\u5954\u3001\u6697\u4E2D\u4E4B\u4E8B\u3002\u9634\u9041\u65F6\u7531\u6731\u96C0\u66FF\u4EE3"
      }
    },
    \u4E5D\u5730: {
      \u6027\u8D28: "\u5409",
      \u795E\u6027: "\u4E5D\u5730\u4E3A\u5764\u4E4B\u8C61\uFF0C\u4E3B\u67D4\u987A\u9759\u6B62\u3001\u5B89\u7A33\u5B88\u6210\u3002\u4E5D\u5730\u4E94\u884C\u5C5E\u571F\uFF0C\u6027\u6566\u539A\u5305\u5BB9\u5982\u5927\u5730\uFF0C\u5229\u4E8E\u56FA\u5B88\u9632\u5FA1\u3002\u5728\u5947\u95E8\u4E2D\u4E5D\u5730\u4EE3\u8868\u86F0\u4F0F\u3001\u85CF\u5F62\u3001\u5B88\u52BF\u3002\u5B9C\u5B88\u4E0D\u5B9C\u653B\uFF0C\u5229\u9690\u4F0F\u85CF\u5F62\u3002\u51E1\u6D4B\u4E8B\u5B9C\u9759\u4E0D\u5B9C\u52A8\u3002\u4E5D\u5730\u65B9\u4F4D\u5229\u4E8E\u85CF\u8EAB\u3001\u79EF\u84C4\u529B\u91CF\u3001\u4EE5\u9038\u5F85\u52B3",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u7A33\u56FA\u3001\u5B88\u6210\u3001\u9759\u6B62\u3001\u5305\u5BB9\u3001\u85CF\u533F\u3001\u9632\u5FA1\u3001\u5B89\u5C45\u3001\u5FCD\u8010\u3001\u539A\u91CD\u3001\u6C89\u7A33\u3001\u86F0\u4F0F\u3001\u4EE5\u9038\u5F85\u52B3\u3001\u50A8\u84C4",
        \u5929\u65F6: "\u9634\u5929\u3001\u9634\u6C89\u6C89\u3001\u5B89\u9759\u65E0\u98CE\u3001\u4E07\u7269\u86F0\u4F0F",
        \u5730\u7406: "\u5E73\u539F\u3001\u7530\u5730\u3001\u5730\u4E0B\u5BA4\u3001\u4ED3\u5E93\u3001\u575A\u56FA\u5821\u5792\u3001\u5730\u7A96\u3001\u9632\u7A7A\u6D1E\u3001\u5730\u6D1E",
        \u4EBA\u7269: "\u6BCD\u4EB2\u3001\u8001\u5987\u3001\u519C\u6C11\u3001\u5B88\u536B\u8005\u3001\u7A33\u91CD\u4E4B\u4EBA\u3001\u5E55\u540E\u7B56\u5212\u8005\u3001\u623F\u4E1C",
        \u6027\u60C5: "\u6C89\u7A33\u539A\u91CD\u3001\u5B89\u5206\u5B88\u5DF1\u3001\u5305\u5BB9\u5FCD\u8010\u3001\u4FDD\u5B88\u8E0F\u5B9E\u3001\u4EFB\u52B3\u4EFB\u6028\u3001\u5BBD\u539A\u5F85\u4EBA",
        \u4EBA\u4F53: "\u8179\u90E8\u3001\u813E\u80C3\u3001\u76AE\u80A4",
        \u9759\u7269: "\u571F\u5730\u3001\u623F\u4EA7\u3001\u5730\u6BEF\u3001\u5EA7\u57AB\u3001\u76FE\u724C\u3001\u5821\u5792\u3001\u5730\u4E0B\u5BA4\u3001\u50A8\u85CF\u54C1",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272",
        \u5176\u5B83: "\u4E5D\u5730\u4E3B\u86F0\u4F0F\u5B88\u6210\uFF0C\u4E34\u4E4B\u5B9C\u85CF\u4E0D\u5B9C\u52A8\u3002\u4EE3\u8868\u56FA\u5B88\u3001\u9632\u5FA1\u3001\u5B89\u5C45\u3001\u50A8\u84C4\u3001\u519C\u4E1A\u3002\u5B9C\u4EE5\u9759\u5236\u52A8\u3001\u4EE5\u9038\u5F85\u52B3"
      }
    },
    \u4E5D\u5929: {
      \u6027\u8D28: "\u5409",
      \u795E\u6027: "\u4E5D\u5929\u4E3A\u4E7E\u4E4B\u8C61\uFF0C\u4E3B\u521A\u5065\u5411\u4E0A\u3001\u79EF\u6781\u8FDB\u53D6\u3002\u4E5D\u5929\u4E94\u884C\u5C5E\u91D1\uFF0C\u6027\u521A\u5065\u5A01\u731B\u5982\u5929\u3002\u5728\u5947\u95E8\u4E2D\u4E5D\u5929\u4EE3\u8868\u79EF\u6781\u8FDB\u53D6\u3001\u4E3B\u52A8\u51FA\u51FB\u3001\u5411\u4E0A\u53D1\u5C55\u3002\u5B9C\u653B\u4E0D\u5B9C\u5B88\uFF0C\u5229\u8FDC\u884C\u9AD8\u4E3E\u3002\u51E1\u6D4B\u4E8B\u5B9C\u52A8\u4E0D\u5B9C\u9759\u3002\u4E5D\u5929\u65B9\u4F4D\u5229\u4E8E\u626C\u65D7\u5450\u558A\u3001\u8D81\u52BF\u51FA\u51FB\u3001\u58F0\u4E1C\u51FB\u897F",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u9AD8\u8FDC\u3001\u8FDB\u53D6\u3001\u5411\u4E0A\u3001\u4E3B\u52A8\u3001\u51FA\u51FB\u3001\u6269\u5F20\u3001\u98DE\u7FD4\u3001\u5347\u817E\u3001\u8FDC\u884C\u3001\u91CE\u5FC3\u3001\u58F0\u52BF\u3001\u9AD8\u8C03\u3001\u5F20\u626C",
        \u5929\u65F6: "\u6674\u6717\u4E07\u91CC\u3001\u78A7\u7A7A\u5982\u6D17\u3001\u9AD8\u7A7A\u3001\u4E07\u91CC\u65E0\u4E91\u3001\u70C8\u65E5\u5F53\u7A7A",
        \u5730\u7406: "\u9AD8\u697C\u3001\u5C71\u9876\u3001\u673A\u573A\u3001\u592A\u7A7A\u3001\u9AD8\u5904\u3001\u8FDC\u65B9\u3001\u8FBD\u9614\u4E4B\u5730\u3001\u5236\u9AD8\u70B9",
        \u4EBA\u7269: "\u9886\u5BFC\u8005\u3001\u5F00\u62D3\u8005\u3001\u5192\u9669\u5BB6\u3001\u98DE\u884C\u5458\u3001\u8FDC\u884C\u8005\u3001\u767B\u5C71\u5BB6\u3001\u519B\u4E8B\u5BB6\u3001\u9AD8\u5C42\u7BA1\u7406",
        \u6027\u60C5: "\u521A\u5065\u52C7\u731B\u3001\u79EF\u6781\u8FDB\u53D6\u3001\u9AD8\u77BB\u8FDC\u77A9\u3001\u96C4\u5FC3\u58EE\u5FD7\u3001\u52C7\u5F80\u76F4\u524D\u3001\u6562\u4E8E\u4EAE\u5251",
        \u4EBA\u4F53: "\u5934\u90E8\u3001\u8111\u90E8\u3001\u9AA8\u9ABC",
        \u9759\u7269: "\u98DE\u673A\u3001\u98CE\u7B5D\u3001\u65D7\u5E1C\u3001\u9AD8\u5854\u3001\u5C4B\u9876\u3001\u5929\u7EBF\u3001\u6C14\u7403",
        \u8272\u5F69: "\u767D\u8272\u3001\u5929\u84DD\u8272",
        \u5176\u5B83: "\u4E5D\u5929\u4E3B\u9AD8\u4E3E\u51FA\u51FB\uFF0C\u4E34\u4E4B\u5B9C\u653B\u4E0D\u5B9C\u5B88\u3002\u4EE3\u8868\u4E3B\u52A8\u51FA\u51FB\u3001\u8FDC\u884C\u51FA\u5DEE\u3001\u5347\u804C\u52A0\u85AA\u3001\u9AD8\u8C03\u884C\u4E8B\u3002\u4E0E\u4E5D\u5730\u4E92\u4E3A\u653B\u5B88"
      }
    },
    \u52FE\u9648: {
      \u6027\u8D28: "\u51F6",
      \u795E\u6027: "\u52FE\u9648\u4E3B\u7530\u571F\u4E89\u8BBC\u3001\u52FE\u8FDE\u7EA0\u7F20\u3002\u52FE\u9648\u4E94\u884C\u5C5E\u571F\uFF0C\u9634\u9041\u4E2D\u4EE3\u66FF\u767D\u864E\u4E4B\u4F4D\uFF08\u7B2C\u4E94\u4F4D\uFF09\u3002\u4E3B\u7275\u8FDE\u4E0D\u6E05\u3001\u5B98\u975E\u7F20\u8EAB\u3001\u7530\u4EA7\u7EA0\u7EB7\u3002\u52FE\u9648\u5982\u52FE\u8FDE\u7EA0\u7F20\uFF0C\u4E00\u65E6\u6CBE\u4E0A\u96BE\u4EE5\u8131\u8EAB\u3002\u5728\u5947\u95E8\u4E2D\u4EE3\u8868\u5730\u4EA7\u5B98\u53F8\u3001\u62D6\u6C93\u4E0D\u51B3\u3001\u52FE\u5FC3\u6597\u89D2",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u7EA0\u7F20\u3001\u7275\u8FDE\u3001\u7530\u4EA7\u3001\u8BC9\u8BBC\u3001\u52FE\u7ED3\u3001\u62D6\u5EF6\u3001\u7EA0\u7EB7\u3001\u4E89\u6267\u3001\u62D6\u6CE5\u5E26\u6C34\u3001\u52FE\u5FC3\u6597\u89D2\u3001\u52FE\u8FDE",
        \u5929\u65F6: "\u9634\u96E8\u8FDE\u7EF5\u3001\u6CE5\u6CDE\u3001\u6F6E\u6E7F\u95F7\u70ED",
        \u5730\u7406: "\u7530\u5730\u3001\u6CD5\u9662\u3001\u4E89\u8BAE\u5730\u5757\u3001\u7EA0\u7EB7\u73B0\u573A\u3001\u519C\u6751\u3001\u6CBC\u6CFD\u5730",
        \u4EBA\u7269: "\u8BC9\u8BBC\u8005\u3001\u7530\u4EA7\u7EA0\u7EB7\u8005\u3001\u7EA0\u7F20\u8005\u3001\u88AB\u7275\u8FDE\u8005\u3001\u519C\u6C11\u3001\u6CE5\u5DE5",
        \u6027\u60C5: "\u7EA0\u7F20\u4E0D\u6E05\u3001\u7275\u8FDE\u9EBB\u70E6\u3001\u56FA\u6267\u4E89\u8BBC\u3001\u65A4\u65A4\u8BA1\u8F83\u3001\u72ED\u9698\u6267\u7740",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u6D88\u5316\u4E0D\u826F\u3001\u6162\u6027\u75C5",
        \u9759\u7269: "\u7530\u5951\u3001\u8BC9\u72B6\u3001\u7EF3\u7D22\u3001\u7EA0\u7F20\u7269\u3001\u6CE5\u571F",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272",
        \u5176\u5B83: "\u52FE\u9648\u4E3B\u7EA0\u7F20\uFF0C\u4E34\u4E4B\u4E3B\u5B98\u53F8\u7275\u8FDE\u3001\u7530\u4EA7\u4E89\u6267\u3002\u9634\u9041\u65F6\u66FF\u4EE3\u767D\u864E\u4F4D\u7F6E\u3002\u51E1\u9047\u52FE\u9648\u4E4B\u4E8B\u987B\u9632\u62D6\u5EF6\u7F20\u8EAB"
      }
    },
    \u6731\u96C0: {
      \u6027\u8D28: "\u51F6",
      \u795E\u6027: "\u6731\u96C0\u4E3B\u53E3\u820C\u662F\u975E\u3001\u6587\u4E66\u4FE1\u606F\u3002\u6731\u96C0\u4E94\u884C\u5C5E\u706B\uFF0C\u9634\u9041\u4E2D\u4EE3\u66FF\u7384\u6B66\u4E4B\u4F4D\uFF08\u7B2C\u516D\u4F4D\uFF09\u3002\u5584\u4E8E\u53E3\u820C\u4E89\u8FA9\u3001\u6587\u4E66\u4F20\u9012\u3002\u5728\u5947\u95E8\u4E2D\u4EE3\u8868\u53E3\u820C\u5B98\u975E\u3001\u6587\u4E66\u7EB7\u4E89\u3001\u6D88\u606F\u4F20\u64AD\u3001\u544A\u72B6\u4E0A\u4E66\u3002\u6731\u96C0\u5584\u9E23\uFF0C\u51E1\u4E34\u4E4B\u5FC5\u6709\u53E3\u820C\u662F\u975E\u6216\u6D88\u606F\u4F20\u64AD",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u53E3\u820C\u3001\u662F\u975E\u3001\u6587\u4E66\u3001\u4FE1\u606F\u3001\u4E89\u8FA9\u3001\u8C23\u8A00\u3001\u4F20\u64AD\u3001\u5BA3\u4F20\u3001\u5B98\u53F8\u3001\u5435\u95F9\u3001\u544A\u72B6\u3001\u68C0\u4E3E",
        \u5929\u65F6: "\u70C8\u65E5\u3001\u5E72\u65F1\u3001\u706B\u70E7\u3001\u9177\u6691",
        \u5730\u7406: "\u6CD5\u9662\u3001\u8BB2\u5802\u3001\u5E7F\u64AD\u7AD9\u3001\u65B0\u95FB\u793E\u3001\u90AE\u5C40\u3001\u7535\u89C6\u53F0\u3001\u4F20\u5A92\u4E2D\u5FC3",
        \u4EBA\u7269: "\u8BF4\u5BA2\u3001\u8BC9\u8BBC\u8005\u3001\u90AE\u5DEE\u3001\u4FE1\u606F\u4F20\u9012\u8005\u3001\u6559\u5E08\u3001\u8BB0\u8005\u3001\u64AD\u97F3\u5458\u3001\u4E3E\u62A5\u8005",
        \u6027\u60C5: "\u5584\u4E8E\u53E3\u820C\u3001\u597D\u8FA9\u597D\u4E89\u3001\u4FE1\u606F\u7075\u901A\u3001\u591A\u5634\u591A\u820C\u3001\u80FD\u8BF4\u4F1A\u9053\u3001\u5584\u4F20\u8C23\u8A00",
        \u4EBA\u4F53: "\u5FC3\u810F\u3001\u820C\u5934\u3001\u53E3\u8154\u3001\u773C\u76EE",
        \u9759\u7269: "\u4FE1\u4EF6\u3001\u6587\u4EF6\u3001\u8BDD\u7B52\u3001\u5587\u53ED\u3001\u5E7F\u544A\u724C\u3001\u901A\u8BAF\u5668\u6750\u3001\u4E3E\u62A5\u4FE1",
        \u8272\u5F69: "\u7EA2\u8272\u3001\u6A59\u8272",
        \u5176\u5B83: "\u6731\u96C0\u4E3B\u53E3\u820C\u6587\u4E66\uFF0C\u4E34\u4E4B\u4E3B\u53E3\u820C\u662F\u975E\u3001\u6587\u4E66\u7EB7\u4E89\u3002\u9634\u9041\u65F6\u66FF\u4EE3\u7384\u6B66\u4F4D\u7F6E\u3002\u51E1\u4E34\u6731\u96C0\u5FC5\u6709\u4FE1\u606F\u4F20\u9012\u6216\u53E3\u820C\u4E4B\u4E89"
      }
    }
  };

  // src/data/gong_wei.json
  var gong_wei_default = {
    "1": {
      \u540D\u79F0: "\u574E\u4E00\u5BAB",
      \u5366\u540D: "\u574E",
      \u4E94\u884C: "\u6C34",
      \u65B9\u4F4D: "\u5317",
      \u5730\u652F: ["\u5B50"],
      \u5BB6\u5EAD: "\u4E2D\u7537",
      \u5366\u6027: "\u574E\u4E3A\u6C34\uFF0C\u4E3B\u9669\u9677\u6D41\u52A8\u3002\u574E\u5366\u8C61\u5F81\u6C34\u7684\u5371\u9669\u4E0E\u667A\u6167\u5E76\u5B58\uFF0C\u5185\u9633\u5916\u9634\u3001\u5916\u67D4\u5185\u521A\u3002\u6C34\u65E0\u5E38\u5F62\u5584\u53D8\u901A\uFF0C\u4F46\u4E5F\u6697\u85CF\u51F6\u9669\u3002\u574E\u4E2D\u6EE1\uFF0C\u5916\u865A\u5185\u5B9E\u3002\u4E94\u5473\u4E3A\u54B8\u3002\u5728\u4EBA\u4F53\u4E3B\u80BE\u548C\u8033\u3002\u5728\u5947\u95E8\u4E2D\u574E\u4E00\u5BAB\u914D\u4F11\u95E8\u3001\u5929\u84EC\u661F\uFF0C\u4E3A\u667A\u8C0B\u6697\u5BB3\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u5B50\u4F4D\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u795E\u540E'\u3002\u795E\u540E\u4E3B\u9634\u79C1\u6697\u6627\u3001\u540E\u5BAB\u5973\u4EBA\u3001\u67D4\u987A\u7384\u5999\u3001\u6697\u4E2D\u4EA4\u6613\u3002\u5B50\u6C34\u4E3A\u81F3\u9634\u4E4B\u4F4D\uFF0C\u4E07\u7269\u5F52\u85CF\u4E8E\u6B64\u800C\u540E\u65B0\u751F\u3002\u795E\u540E\u4E34\u4E4B\u4E3B\u6709\u5973\u6027\u8D35\u4EBA\u6697\u52A9\u3001\u6216\u9634\u79C1\u60C5\u611F\u4E4B\u4E8B\u3002\u5B50\u53C8\u4E3A\u9F20\u3001\u4E3A\u591C\u3001\u4E3A\u6697\u3001\u4E3A\u7A83\uFF0C\u6545\u574E\u4E00\u5BAB\u6697\u5408\u76D7\u8D3C\u5C0F\u4EBA\u4E4B\u8C61",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5371\u9669\u3001\u667A\u6167\u3001\u9677\u9631\u3001\u6D41\u52A8\u3001\u9690\u60A3\u3001\u9669\u8C61\u3001\u53D8\u901A\u3001\u5706\u6ED1\u3001\u6697\u85CF\u3001\u56F0\u5883\u3001\u52B3\u5FC3\u3001\u8C0B\u7565\u3001\u9634\u79C1",
        \u5929\u65F6: "\u96E8\u3001\u96EA\u3001\u6708\u3001\u9732\u3001\u971C\u3001\u4E25\u5BD2\u3001\u6D2A\u6C34\u3001\u5927\u96FE\u3001\u51AC\u5B63\u3001\u5B50\u591C",
        \u5730\u7406: "\u6CB3\u6D41\u3001\u6E56\u6CCA\u3001\u6C34\u4E95\u3001\u6C34\u6C9F\u3001\u4F4E\u6D3C\u5904\u3001\u7801\u5934\u3001\u6E2F\u53E3\u3001\u6C34\u5E93\u3001\u4E0B\u6C34\u9053\u3001\u9C7C\u5858\u3001\u6CC9\u773C\u3001\u540E\u5BAB",
        \u4EBA\u7269: "\u4E2D\u5E74\u7537\u5B50\u3001\u6E14\u6C11\u3001\u9152\u5F92\u3001\u76D7\u8D3C\u3001\u6697\u63A2\u3001\u6C34\u5229\u5DE5\u4F5C\u8005\u3001\u8239\u5DE5\u3001\u9152\u5546\u3001\u672F\u58EB\u3001\u5993\u5973\u3001\u6697\u604B\u8005",
        \u6027\u60C5: "\u806A\u660E\u591A\u8C0B\u3001\u5706\u6ED1\u53D8\u901A\u3001\u5916\u67D4\u5185\u521A\u3001\u5FC3\u601D\u7F1C\u5BC6\u3001\u5584\u4E8E\u9690\u5FCD\u3001\u52B3\u788C\u5954\u6CE2",
        \u5F62\u6001: "\u9762\u9ED1\u4F53\u7626\u3001\u6B65\u6001\u98D8\u5FFD\u3001\u58F0\u97F3\u4F4E\u6C89",
        \u4EBA\u4F53: "\u80BE\u810F\u3001\u8033\u6735\u3001\u8840\u6DB2\u3001\u8170\u90E8\u3001\u6CCC\u5C3F\u7CFB\u7EDF\u3001\u751F\u6B96\u7CFB\u7EDF\u3001\u9AA8\u9AD3",
        \u9759\u7269: "\u6C34\u4EA7\u54C1\u3001\u9152\u7C7B\u3001\u54B8\u5473\u98DF\u54C1\u3001\u58A8\u6C41\u3001\u6CB9\u7C7B\u3001\u6DB2\u6001\u7269\u54C1\u3001\u6E14\u5177\u3001\u591C\u660E\u73E0",
        \u8272\u5F69: "\u9ED1\u8272\u3001\u6DF1\u84DD\u8272",
        \u65F6\u95F4: "\u51AC\u5B63\u3001\u5B50\u6708\u3001\u5B50\u65E5\u3001\u5B50\u65F6\u3001\u519C\u5386\u5341\u4E00\u6708\u3001\u591C\u534A"
      }
    },
    "2": {
      \u540D\u79F0: "\u5764\u4E8C\u5BAB",
      \u5366\u540D: "\u5764",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u897F\u5357",
      \u5730\u652F: ["\u672A", "\u7533"],
      \u5BB6\u5EAD: "\u6BCD\u4EB2",
      \u5366\u6027: "\u5764\u4E3A\u5730\uFF0C\u4E3B\u987A\u627F\u5305\u5BB9\u3002\u5764\u516D\u65AD\uFF0C\u5168\u9634\u4E4B\u5366\uFF0C\u7EAF\u9634\u81F3\u67D4\u3002\u539A\u5FB7\u8F7D\u7269\u3002\u4E94\u5473\u4E3A\u7518\u3002\u5728\u4EBA\u4F53\u4E3B\u813E\u548C\u8179\u3002\u5728\u5947\u95E8\u4E2D\u5764\u4E8C\u5BAB\u914D\u6B7B\u95E8\u3001\u5929\u82AE\u661F\uFF08\u5929\u79BD\u5BC4\u6B64\uFF09\uFF0C\u4E3A\u75BE\u75C5\u4E27\u4EA1\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u672A\u4F4D\u4E3A\u5927\u516D\u58EC'\u5C0F\u5409'\uFF0C\u7533\u4F4D\u4E3A'\u4F20\u9001'\u3002\u5C0F\u5409\u4E3B\u5A5A\u59FB\u559C\u5E86\u3001\u5987\u4EBA\u4E4B\u4E8B\u3001\u9152\u98DF\u5BB4\u4F1A\u3001\u548C\u987A\u5409\u5229\u3002\u4F20\u9001\u4E3B\u8FC1\u79FB\u53D8\u52A8\u3001\u9053\u8DEF\u9A7F\u9012\u3001\u4FE1\u4F7F\u5FEB\u62A5\u3001\u8FDC\u884C\u51FA\u5DEE\u3002\u5764\u4E8C\u5BAB\u517C\u6709\u5C0F\u5409\u7684\u67D4\u987A\u548C\u5408\u4E0E\u4F20\u9001\u7684\u8FC1\u79FB\u53D8\u52A8\u2014\u2014\u6B64\u5BAB\u867D\u914D\u6B7B\u95E8\u4E3B\u51F6\uFF0C\u4F46\u5C0F\u5409\u6697\u793A\u4E27\u4E2D\u6709\u559C\uFF08\u5982\u9057\u4EA7\u7EE7\u627F\uFF09\uFF0C\u4F20\u9001\u6697\u793A\u7075\u67E9\u8FDC\u9001\u6216\u8FC1\u575F",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5305\u5BB9\u3001\u987A\u4ECE\u3001\u52B3\u4F5C\u3001\u4F17\u4EBA\u3001\u67D4\u987A\u3001\u517B\u80B2\u3001\u627F\u8F7D\u3001\u5E7F\u5927\u3001\u4FDD\u5B88\u3001\u539A\u91CD\u3001\u65B9\u6B63\u3001\u751F\u517B\u3001\u8FC1\u79FB",
        \u5929\u65F6: "\u9634\u5929\u3001\u96FE\u973E\u3001\u95F7\u70ED\u3001\u65E0\u98CE\u3001\u9634\u6C89\u3001\u5730\u6C14\u4E0A\u5347",
        \u5730\u7406: "\u7530\u91CE\u3001\u5E73\u539F\u3001\u5E7F\u573A\u3001\u4ED3\u5E93\u3001\u519C\u6751\u3001\u8352\u5730\u3001\u6C34\u6CE5\u5730\u3001\u505C\u8F66\u573A\u3001\u4E61\u6751\u3001\u9A7F\u7AD9",
        \u4EBA\u7269: "\u6BCD\u4EB2\u3001\u8001\u5987\u4EBA\u3001\u519C\u592B\u3001\u5927\u4F17\u3001\u5BE1\u5987\u3001\u4EA7\u5987\u3001\u4FDD\u59C6\u3001\u5BB6\u5EAD\u4E3B\u5987\u3001\u540E\u52E4\u4EBA\u5458\u3001\u5FEB\u9012\u5458",
        \u6027\u60C5: "\u6E29\u987A\u5BBD\u539A\u3001\u4EFB\u52B3\u4EFB\u6028\u3001\u4FDD\u5B88\u56FA\u6267\u3001\u5305\u5BB9\u5927\u5EA6\u3001\u9ED8\u9ED8\u65E0\u95FB\u3001\u9006\u6765\u987A\u53D7",
        \u5F62\u6001: "\u9762\u9EC4\u4F53\u80D6\u3001\u52A8\u4F5C\u8FDF\u7F13\u3001\u4F53\u6001\u4E30\u6EE1\u3001\u6734\u5B9E",
        \u4EBA\u4F53: "\u8179\u90E8\u3001\u813E\u80C3\u3001\u76AE\u80A4\u3001\u808C\u8089\u3001\u6D88\u5316\u7CFB\u7EDF",
        \u9759\u7269: "\u5E03\u5339\u3001\u5668\u76BF\u3001\u7CAE\u98DF\u3001\u9676\u74F7\u3001\u571F\u4EA7\u54C1\u3001\u751C\u98DF\u3001\u88AB\u8925\u3001\u68C9\u82B1\u3001\u5305\u88F9",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272\u3001\u68D5\u8272",
        \u65F6\u95F4: "\u957F\u590F\u3001\u672A\u7533\u6708\u3001\u519C\u5386\u516D\u4E03\u6708\u3001\u56DB\u5B63\u672B\u540418\u5929"
      }
    },
    "3": {
      \u540D\u79F0: "\u9707\u4E09\u5BAB",
      \u5366\u540D: "\u9707",
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C",
      \u5730\u652F: ["\u536F"],
      \u5BB6\u5EAD: "\u957F\u7537",
      \u5366\u6027: "\u9707\u4E3A\u96F7\uFF0C\u4E3B\u52A8\u8361\u6FC0\u53D1\u3002\u4E00\u9633\u751F\u4E8E\u4E0B\u800C\u52A8\u4E8E\u5730\u9762\uFF0C\u5982\u96F7\u60CA\u86F0\u4E07\u7269\u82CF\u9192\u3002\u9707\u4EF0\u76C2\u72B6\uFF0C\u4E0B\u5B9E\u4E0A\u865A\u3002\u4E94\u5473\u4E3A\u9178\u3002\u5728\u4EBA\u4F53\u4E3B\u809D\u548C\u8DB3\u3002\u5728\u5947\u95E8\u4E2D\u9707\u4E09\u5BAB\u914D\u4F24\u95E8\u3001\u5929\u51B2\u661F\uFF0C\u4E3A\u4E89\u6597\u8FD0\u52A8\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u536F\u4F4D\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u592A\u51B2'\u3002\u592A\u51B2\u4E3B\u51FA\u884C\u8FDC\u884C\u3001\u95E8\u6237\u51FA\u5165\u3001\u8F66\u9A6C\u4EA4\u901A\u3001\u8E81\u52A8\u5954\u8D70\u3002\u536F\u6728\u4E3A\u4EF2\u6625\u4E4B\u6708\uFF0C\u8349\u6728\u8302\u76DB\u3001\u751F\u673A\u52C3\u53D1\u3002\u592A\u51B2\u5584\u52A8\u4E0D\u5584\u9759\uFF0C\u6240\u4E34\u4E4B\u65B9\u4E3B\u6709\u6765\u5F80\u51FA\u5165\u4E4B\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u9707\u4E09\u5BAB\u914D\u4F24\u95E8\uFF0C\u592A\u51B2\u7684\u5954\u8D70\u51FA\u884C\u7279\u6027\u4E0E\u4F24\u95E8\u7684\u8F66\u8F86\u8FD0\u52A8\u5B8C\u5168\u543B\u5408\u2014\u2014\u9707\u4E09\u5BAB\u662F\u9884\u6D4B\u51FA\u884C\u3001\u8F66\u8F86\u3001\u8FD0\u52A8\u7684\u6838\u5FC3\u5BAB\u4F4D",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u884C\u52A8\u3001\u7ADE\u4E89\u3001\u594B\u6597\u3001\u60CA\u52A8\u3001\u8D77\u59CB\u3001\u5F00\u521B\u3001\u7206\u53D1\u3001\u51B2\u51FB\u3001\u6025\u901F\u3001\u9707\u52A8\u3001\u58F0\u97F3\u3001\u53D1\u4EE4\u3001\u51FA\u884C\u3001\u8F66\u9A6C",
        \u5929\u65F6: "\u96F7\u7535\u3001\u5730\u9707\u3001\u6625\u98CE\u3001\u72C2\u98CE\u3001\u66B4\u96E8\u521D\u6B47\u3001\u60CA\u86F0\u3001\u6625\u96F7",
        \u5730\u7406: "\u9053\u8DEF\u3001\u95F9\u5E02\u3001\u68EE\u6797\u3001\u6218\u573A\u3001\u8FD0\u52A8\u573A\u3001\u97F3\u4E50\u5385\u3001\u8F66\u7AD9\u3001\u9AD8\u901F\u8DEF\u3001\u6797\u836B\u9053\u3001\u95E8\u6237",
        \u4EBA\u7269: "\u957F\u7537\u3001\u519B\u4EBA\u3001\u53F8\u673A\u3001\u8FD0\u52A8\u5458\u3001\u521B\u4E1A\u8005\u3001\u5148\u950B\u3001\u63A2\u9669\u8005\u3001\u53D1\u660E\u5BB6\u3001\u9996\u521B\u8005\u3001\u95E8\u536B",
        \u6027\u60C5: "\u52C7\u731B\u679C\u6562\u3001\u6025\u8E81\u51B2\u52A8\u3001\u6562\u505A\u6562\u4E3A\u3001\u79EF\u6781\u4E3B\u52A8\u3001\u96F7\u5389\u98CE\u884C\u3001\u6027\u6025\u597D\u52A8",
        \u5F62\u6001: "\u8EAB\u6750\u9AD8\u5927\u3001\u9762\u8272\u9752\u767D\u3001\u6B65\u4F10\u77EB\u5065\u3001\u7CBE\u529B\u65FA\u76DB\u3001\u58F0\u97F3\u6D2A\u4EAE",
        \u4EBA\u4F53: "\u8DB3\u90E8\u3001\u809D\u810F\u3001\u7B4B\u9AA8\u3001\u795E\u7ECF\u7CFB\u7EDF\u3001\u58F0\u5E26\u3001\u56DB\u80A2",
        \u9759\u7269: "\u8F66\u8F86\u3001\u4E50\u5668\u3001\u9F13\u3001\u949F\u3001\u7206\u7AF9\u3001\u6728\u5236\u54C1\u3001\u8FD0\u52A8\u5668\u6750\u3001\u4EA4\u901A\u5DE5\u5177",
        \u8272\u5F69: "\u78A7\u7EFF\u8272\u3001\u9752\u8272",
        \u65F6\u95F4: "\u6625\u5B63\u3001\u536F\u6708\u3001\u536F\u65E5\u3001\u536F\u65F6\u3001\u519C\u5386\u4E8C\u6708"
      }
    },
    "4": {
      \u540D\u79F0: "\u5DFD\u56DB\u5BAB",
      \u5366\u540D: "\u5DFD",
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C\u5357",
      \u5730\u652F: ["\u8FB0", "\u5DF3"],
      \u5BB6\u5EAD: "\u957F\u5973",
      \u5366\u6027: "\u5DFD\u4E3A\u98CE\uFF0C\u4E94\u884C\u5C5E\u6728\u3002\u4E94\u5473\u4E3A\u9178\u3002\u5DFD\u4E0B\u65AD\uFF0C\u4E0A\u5B9E\u4E0B\u865A\u5982\u98CE\u5165\u5730\u3002\u98CE\u65E0\u5E38\u6001\u5584\u6E17\u5165\uFF0C\u5DFD\u5165\u4E5F\u3002\u5728\u4EBA\u4F53\u4E3B\u809D\u80C6\u548C\u80A1\u3002\u5728\u5947\u95E8\u4E2D\u5DFD\u56DB\u5BAB\u914D\u675C\u95E8\u3001\u5929\u8F85\u661F\uFF0C\u4E3A\u6587\u6559\u9690\u85CF\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u8FB0\u4F4D\u4E3A\u5927\u516D\u58EC'\u5929\u7F61'\uFF0C\u5DF3\u4F4D\u4E3A'\u592A\u4E59'\u3002\u5929\u7F61\u4E3B\u5211\u72F1\u6597\u8BBC\u3001\u6218\u6597\u89D2\u529B\u3001\u521A\u731B\u7834\u574F\u3001\u98CE\u4F2F\u96E8\u5E08\u3002\u8FB0\u4E3A\u6C34\u5E93\u3001\u9F99\u4E4B\u672C\u6C14\u3001\u5929\u7F61\u5982\u5317\u6597\u4E03\u661F\u7F61\u6C14\u51CC\u5389\u3002\u592A\u4E59\u4E3B\u6587\u4E66\u4FE1\u606F\u3001\u9053\u8DEF\u53E3\u820C\u3001\u7089\u706B\u7076\u53F0\u3002\u5DFD\u56DB\u5BAB\u517C\u6709\u5929\u7F61\u7684\u521A\u731B\uFF08\u8FB0\u4E3A\u9F99\uFF0C\u6697\u85CF\u529B\u91CF\uFF09\u4E0E\u592A\u4E59\u7684\u6587\u4E66\u4FE1\u606F\u2014\u2014\u6B64\u5BAB\u867D\u914D\u675C\u95E8\u4E3B\u9690\u85CF\uFF0C\u4F46\u5929\u7F61\u6697\u793A\u6697\u4E2D\u89D2\u529B\u3001\u592A\u4E59\u6697\u793A\u79D8\u5BC6\u6587\u4E66\u4F20\u9012",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u4F20\u9001\u3001\u7A7A\u865A\u3001\u67D4\u548C\u3001\u987A\u4ECE\u3001\u8F7B\u5FEB\u3001\u6D41\u52A8\u3001\u5F98\u5F8A\u3001\u6E17\u5165\u3001\u81EA\u7531\u8FD0\u52A8\u3001\u5954\u6CE2\u3001\u72B9\u8C6B\u4E0D\u51B3\u3001\u6697\u4E2D\u89D2\u529B",
        \u5929\u65F6: "\u98CE",
        \u5730\u7406: "\u4E1C\u5357\u65B9\u3001\u8349\u6728\u8302\u79C0\u4E4B\u6240\u3001\u82B1\u679C\u83DC\u56ED\u3001\u5C71\u6797\u3001\u8349\u539F\u3001\u5BFA\u89C2\u697C\u53F0\u3001\u90AE\u5C40\u3001\u957F\u5ECA\u3001\u7535\u68AF\u3001\u901A\u98CE\u9053\u3001\u51FA\u5165\u53E3\u3001\u9F99\u8109",
        \u4EBA\u7269: "\u957F\u5973\u3001\u79C0\u58EB\u3001\u5BE1\u5987\u3001\u59BB\u5B50\u3001\u5973\u53CB\u3001\u51FA\u7248\u4E1A\u3001\u6559\u5E08\u3001\u50E7\u5C3C\u3001\u4ED9\u9053\u4E4B\u4EBA\u3001\u6D41\u6D6A\u8005\u3001\u81EA\u7531\u804C\u4E1A\u8005\u3001\u5F8B\u5E08",
        \u6027\u60C5: "\u4F18\u67D4\u5BE1\u65AD\u3001\u8F7B\u98D8\u8F7B\u6D6E\u3001\u67D4\u548C\u8C26\u865A\u3001\u5FC3\u60C5\u5F98\u5F8A\u3001\u6697\u4E2D\u521A\u731B",
        \u5F62\u6001: "\u70DF\u72B6\u6C14\u6001\u3001\u8F7B\u98D8\u8F7B\u6D6E",
        \u4EBA\u4F53: "\u6C14\u7BA1\u3001\u795E\u7ECF\u3001\u5DE6\u80A9\u3001\u80A1\u3001\u80F1",
        \u9759\u7269: "\u6247\u5B50\u3001\u7535\u98CE\u6247\u3001\u9F13\u98CE\u673A\u3001\u901A\u98CE\u673A\u5668\u3001\u6811\u6728\u3001\u6728\u5236\u54C1\u3001\u4E1D\u7EF8\u3001\u7EF3\u7D22\u3001\u6C14\u7403\u3001\u98CE\u7B5D\u3001\u7EB8\u5F20\u3001\u6709\u9999\u5473\u7684\u4E1C\u897F\u3001\u5404\u79CD\u7968\u636E",
        \u8272\u5F69: "\u9752\u7EFF\u3001\u78A7\u7EFF\u3001\u6D45\u767D\u8272",
        \u65F6\u95F4: "\u6625\u590F\u4E4B\u4EA4\u3001\u8FB0\u5DF3\u6708\u65E5\u65F6\u3001\u4E8C\u4E94\u516B\u6708\u65E5\u3001\u4E09\u6708"
      }
    },
    "5": {
      \u540D\u79F0: "\u4E2D\u4E94\u5BAB",
      \u5366\u540D: "\u4E2D",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E2D\u592E",
      \u5730\u652F: [],
      \u5BB6\u5EAD: "\u6838\u5FC3",
      \u5366\u6027: "\u4E2D\u5BAB\u5C45\u56DB\u6B63\u4E4B\u4E2D\uFF0C\u7EDF\u6444\u516B\u65B9\u3002\u592A\u6781\u4E4B\u4F4D\u3001\u4E07\u7269\u5F52\u85CF\u4E4B\u6240\u3002\u4E94\u884C\u5C5E\u571F\uFF0C\u4E3A\u5148\u5929\u592A\u6781\u3001\u540E\u5929\u67A2\u7EBD\u3002\u4E2D\u5BAB\u65E0\u95E8\u65E0\u661F\u843D\u5165\uFF0C\u5929\u79BD\u5929\u82AE\u5BC4\u6B64\uFF0C\u65CB\u8F6C\u5206\u5E03\u3002\u5728\u5947\u95E8\u4E2D\u4E2D\u4E94\u5BAB\u662F\u8F6C\u76D8\u4E4B\u8F74\u5FC3\uFF0C\u4E07\u7269\u7686\u7531\u6B64\u751F\u5E76\u5F52\u4E8E\u6B64",
      \u516D\u58EC\u5C06\u795E: "\u4E2D\u5BAB\u65E0\u56FA\u5B9A\u5730\u652F\uFF0C\u4E3A\u592A\u6781\u4E4B\u4F4D\u3002\u5728\u5927\u516D\u58EC\u4E2D\u4E2D\u5BAB\u4E3A\u65E5\u5E72\u672C\u4F4D\uFF0C\u4E07\u7269\u5F52\u4E8E\u4E2D\u67A2\u3002\u4E2D\u5BAB\u4E0D\u914D\u5C06\u795E\u4F46\u7EDF\u6444\u5341\u4E8C\u5C06\uFF0C\u5982\u540C\u5929\u79BD\u5C45\u4E2D\u7EDF\u6444\u516B\u65B9",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6838\u5FC3\u3001\u67A2\u7EBD\u3001\u8C03\u548C\u3001\u4E2D\u5FC3\u3001\u7EDF\u9886\u3001\u592A\u6781\u3001\u63A7\u5236\u3001\u5E73\u8861\u3001\u4E2D\u67A2\u3001\u539F\u70B9",
        \u5929\u65F6: "\u56DB\u5B63\u4EA4\u66FF\u4E4B\u9645\u3001\u4E0D\u9634\u4E0D\u9633",
        \u5730\u7406: "\u4E2D\u5FC3\u533A\u57DF\u3001\u5341\u5B57\u8DEF\u53E3\u3001\u5E7F\u573A\u4E2D\u5FC3\u3001\u653F\u5E9C\u4E2D\u67A2\u3001\u5FC3\u810F\u5730\u5E26",
        \u4EBA\u7269: "\u6838\u5FC3\u4EBA\u7269\u3001\u8C03\u5EA6\u8005\u3001\u4E2D\u95F4\u4EBA\u3001\u4E3B\u7BA1\u3001\u6700\u9AD8\u51B3\u7B56\u8005",
        \u6027\u60C5: "\u7A33\u91CD\u4E2D\u6B63\u3001\u516C\u6B63\u65E0\u79C1\u3001\u7EDF\u9886\u5168\u5C40\u3001\u4E0D\u504F\u4E0D\u501A",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u8179\u4E2D\u592E\u3001\u6D88\u5316\u7CFB\u7EDF",
        \u9759\u7269: "\u65D7\u5E1C\u3001\u5370\u7AE0\u3001\u6838\u5FC3\u8BBE\u5907\u3001\u5929\u5E73\u3001\u6307\u5357\u9488",
        \u8272\u5F69: "\u9EC4\u8272",
        \u65F6\u95F4: "\u56DB\u5B63\u571F\u65FA\u4E4B\u65E5\u3001\u56DB\u7ACB\u524D18\u65E5"
      }
    },
    "6": {
      \u540D\u79F0: "\u4E7E\u516D\u5BAB",
      \u5366\u540D: "\u4E7E",
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F\u5317",
      \u5730\u652F: ["\u620C", "\u4EA5"],
      \u5BB6\u5EAD: "\u7236\u4EB2",
      \u5366\u6027: "\u4E7E\u4E3A\u5929\uFF0C\u4E3B\u521A\u5065\u9886\u5BFC\u3002\u4E7E\u4E09\u8FDE\uFF0C\u7EAF\u9633\u81F3\u521A\u3002\u5929\u884C\u5065\u541B\u5B50\u4EE5\u81EA\u5F3A\u4E0D\u606F\u3002\u4E94\u5473\u4E3A\u8F9B\u3002\u5728\u4EBA\u4F53\u4E3B\u5934\u548C\u80BA\u3002\u5728\u5947\u95E8\u4E2D\u4E7E\u516D\u5BAB\u914D\u5F00\u95E8\u3001\u5929\u5FC3\u661F\uFF0C\u4E3A\u9886\u5BFC\u51B3\u7B56\u4E4B\u5BAB\u3001\u6C42\u5B98\u4E4B\u9996",
      \u516D\u58EC\u5C06\u795E: "\u620C\u4F4D\u4E3A\u5927\u516D\u58EC'\u6CB3\u9B41'\uFF0C\u4EA5\u4F4D\u4E3A'\u767B\u660E'\u3002\u6CB3\u9B41\u4E3B\u7262\u72F1\u5211\u7F5A\u3001\u9634\u6697\u5E7D\u95ED\u3001\u575F\u5893\u4E89\u8BBC\u3001\u5B98\u5E9C\u7EA6\u675F\u3002\u4EA5\u4F4D\u767B\u660E\u4E3B\u9634\u96E8\u6C34\u707E\u3001\u6697\u6627\u4E0D\u660E\u3001\u9690\u533F\u79C1\u60C5\u3001\u9152\u8272\u4E4B\u4E8B\u3002\u4E7E\u516D\u5BAB\u867D\u914D\u5F00\u95E8\u5927\u5409\uFF0C\u4F46\u6CB3\u9B41\u6697\u793A\u6743\u529B\u80CC\u540E\u7684\u6CD5\u5F8B\u7EA6\u675F\u4E0E\u7262\u72F1\u98CE\u9669\u2014\u2014\u9886\u5BFC\u4E4B\u4F4D\u65E2\u6709\u6743\u5A01\u4E5F\u6709\u6CD5\u7EAA\u3002\u767B\u660E\u7684\u6697\u6627\u4E4B\u6027\u5219\u6697\u793A\u4E7E\u5BAB\u9AD8\u5C42\u51B3\u7B56\u4E2D\u5E38\u6709\u4E0D\u4E3A\u4EBA\u77E5\u7684\u9690\u79D8\u5185\u60C5",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u9886\u5BFC\u3001\u6743\u5A01\u3001\u521A\u5065\u3001\u8FDB\u53D6\u3001\u5706\u6EE1\u3001\u5145\u5B9E\u3001\u6218\u4E89\u3001\u51B3\u7B56\u3001\u5C0A\u8D35\u3001\u5929\u547D\u3001\u56FD\u5BB6\u3001\u89C4\u5F8B\u3001\u6CD5\u7EAA",
        \u5929\u65F6: "\u6674\u5929\u3001\u51B0\u96F9\u3001\u4E25\u5BD2\u3001\u6674\u7A7A\u4E07\u91CC\u3001\u897F\u5317\u98CE",
        \u5730\u7406: "\u9996\u90FD\u3001\u653F\u5E9C\u3001\u9AD8\u697C\u3001\u5BAB\u6BBF\u3001\u91D1\u5C5E\u5EFA\u7B51\u3001\u897F\u5317\u65B9\u3001\u9AD8\u5904\u3001\u540D\u80DC\u4F1F\u8FF9\u3001\u6CD5\u9662",
        \u4EBA\u7269: "\u7236\u4EB2\u3001\u9886\u5BFC\u3001\u957F\u8F88\u3001\u5B98\u5458\u3001\u8001\u677F\u3001\u521B\u59CB\u4EBA\u3001\u529F\u52CB\u4E4B\u4EBA\u3001\u56FD\u5BB6\u5143\u9996\u3001\u540D\u4EBA\u3001\u6CD5\u5B98",
        \u6027\u60C5: "\u521A\u5065\u8FDB\u53D6\u3001\u679C\u51B3\u82F1\u660E\u3001\u81EA\u5F3A\u4E0D\u606F\u3001\u9AD8\u77BB\u8FDC\u77A9\u3001\u5A01\u4E25\u5E84\u91CD\u3001\u6B63\u4E49\u51DB\u7136",
        \u5F62\u6001: "\u9762\u65B9\u989D\u5BBD\u3001\u4F53\u9B44\u5065\u58EE\u3001\u6C14\u5B87\u8F69\u6602",
        \u4EBA\u4F53: "\u5934\u90E8\u3001\u9AA8\u9ABC\u3001\u80BA\u3001\u5927\u80A0\u3001\u53F3\u817F",
        \u9759\u7269: "\u91D1\u94F6\u73E0\u5B9D\u3001\u5706\u5F62\u7269\u54C1\u3001\u540D\u8868\u3001\u5E3D\u5B50\u3001\u955C\u5B50\u3001\u7CBE\u5BC6\u4EEA\u5668\u3001\u7389\u5668\u3001\u6CD5\u69CC",
        \u8272\u5F69: "\u767D\u8272\u3001\u91D1\u8272\u3001\u94F6\u8272",
        \u65F6\u95F4: "\u79CB\u672B\u51AC\u521D\u3001\u620C\u4EA5\u6708\u3001\u519C\u5386\u4E5D\u5341\u6708"
      }
    },
    "7": {
      \u540D\u79F0: "\u5151\u4E03\u5BAB",
      \u5366\u540D: "\u5151",
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F",
      \u5730\u652F: ["\u9149"],
      \u5BB6\u5EAD: "\u5C11\u5973",
      \u5366\u6027: "\u5151\u4E3A\u6CFD\uFF0C\u4E3B\u559C\u60A6\u8A00\u8BF4\u3002\u5151\u4E0A\u7F3A\uFF0C\u4E0A\u865A\u4E0B\u5B9E\u5982\u53E3\u8BF4\u8BDD\u3002\u5584\u4E8E\u8A00\u8F9E\u4EA4\u6D41\u4E0E\u559C\u60A6\u3002\u4E94\u5473\u4E3A\u8F9B\u3002\u5728\u4EBA\u4F53\u4E3B\u53E3\u548C\u80BA\u3002\u5728\u5947\u95E8\u4E2D\u5151\u4E03\u5BAB\u914D\u60CA\u95E8\u3001\u5929\u67F1\u661F\uFF0C\u4E3A\u53E3\u820C\u5B98\u8BBC\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u9149\u4F4D\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u4ECE\u9B41'\u3002\u4ECE\u9B41\u4E3B\u9634\u79C1\u9152\u8272\u3001\u5C11\u5973\u7F8E\u5987\u3001\u91D1\u94F6\u9996\u9970\u3001\u66A7\u6627\u60C5\u4E8B\u3002\u9149\u91D1\u4E3A\u4EF2\u79CB\u4E4B\u6708\uFF0C\u4E07\u7269\u6210\u719F\u6536\u83B7\u3002\u4ECE\u9B41\u559C\u597D\u9152\u8272\u5A31\u4E50\uFF0C\u5584\u4E8E\u793E\u4EA4\u5E94\u916C\u3002\u5728\u5947\u95E8\u4E2D\u5151\u4E03\u5BAB\u672C\u5C31\u4E3B\u53E3\u820C\u5A31\u4E50\uFF0C\u4ECE\u9B41\u7684\u9152\u8272\u66A7\u6627\u7279\u6027\u66F4\u52A0\u5F3A\u5316\u4E86\u5151\u5BAB\u7684\u4EAB\u4E50\u5C5E\u6027\u2014\u2014\u6D4B\u611F\u60C5\u3001\u9152\u5BB4\u3001\u5A31\u4E50\u5747\u770B\u5151\u4E03\u5BAB",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u559C\u60A6\u3001\u8A00\u8BF4\u3001\u53E3\u820C\u3001\u6BC1\u6298\u3001\u996E\u98DF\u3001\u6B4C\u5531\u3001\u8FA9\u8BBA\u3001\u901A\u8FBE\u3001\u5FEB\u4E50\u3001\u5A31\u4E50\u3001\u7F3A\u635F\u3001\u9152\u8272\u3001\u66A7\u6627",
        \u5929\u65F6: "\u79CB\u96E8\u3001\u9732\u6C34\u3001\u6B8B\u8679\u3001\u65B0\u6708\u3001\u8584\u96FE\u3001\u91D1\u98CE\u9001\u723D",
        \u5730\u7406: "\u6CBC\u6CFD\u3001\u7F3A\u53E3\u5904\u3001\u8DEF\u53E3\u3001\u5A31\u4E50\u573A\u6240\u3001\u8BB2\u5802\u3001\u9910\u9986\u3001\u6B4C\u5385\u3001\u7F8E\u5BB9\u9662\u3001\u7259\u79D1\u3001\u5F8B\u5E08\u697C\u3001\u9152\u5427",
        \u4EBA\u7269: "\u5C11\u5973\u3001\u6B4C\u624B\u3001\u5F8B\u5E08\u3001\u6F14\u8BF4\u5BB6\u3001\u60C5\u4EBA\u3001\u53A8\u5E08\u3001\u7259\u533B\u3001\u4E3B\u6301\u4EBA\u3001\u6559\u5E08\u3001\u7FFB\u8BD1\u3001\u7F8E\u5973\u3001\u9152\u4FDD",
        \u6027\u60C5: "\u53E3\u624D\u4F36\u4FD0\u3001\u5584\u4E8E\u4EA4\u9645\u3001\u559C\u5E86\u4E50\u89C2\u3001\u597D\u4EAB\u53D7\u3001\u5584\u8FA9\u80FD\u8BF4\u3001\u5FC3\u7075\u624B\u5DE7\u3001\u7231\u597D\u9152\u8272",
        \u5F62\u6001: "\u9762\u767D\u5507\u7EA2\u3001\u58F0\u97F3\u6E05\u8106\u3001\u8EAB\u6750\u4FEE\u957F\u3001\u7B11\u5BB9\u751C\u7F8E\u3001\u5BB9\u8C8C\u59E3\u597D",
        \u4EBA\u4F53: "\u53E3\u8154\u3001\u7259\u9F7F\u3001\u54BD\u5589\u3001\u80BA\u90E8\u3001\u53F3\u80C1\u3001\u820C\u5934\u3001\u6C14\u7BA1",
        \u9759\u7269: "\u9910\u5177\u3001\u4E50\u5668\u3001\u526A\u5200\u3001\u9996\u9970\u3001\u5316\u5986\u54C1\u3001\u98DF\u54C1\u3001\u8BDD\u7B52\u3001\u7F8E\u9152\u3001\u91D1\u94F6\u9970\u54C1",
        \u8272\u5F69: "\u767D\u8272\u3001\u94F6\u8272",
        \u65F6\u95F4: "\u79CB\u5B63\u3001\u9149\u6708\u3001\u9149\u65E5\u3001\u9149\u65F6\u3001\u519C\u5386\u516B\u6708"
      }
    },
    "8": {
      \u540D\u79F0: "\u826E\u516B\u5BAB",
      \u5366\u540D: "\u826E",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E1C\u5317",
      \u5730\u652F: ["\u4E11", "\u5BC5"],
      \u5BB6\u5EAD: "\u5C11\u7537",
      \u5366\u6027: "\u826E\u4E3A\u5C71\uFF0C\u4E3B\u9759\u6B62\u5B89\u7A33\u3002\u826E\u8986\u7897\uFF0C\u4E0A\u5B9E\u4E0B\u865A\u5982\u5C71\u6839\u6DF1\u56FA\u3002\u77E5\u6B62\u800C\u6B62\u3001\u5F53\u884C\u5219\u884C\u3002\u4E94\u5473\u4E3A\u7518\u3002\u5728\u4EBA\u4F53\u4E3B\u624B\u548C\u813E\u3002\u5728\u5947\u95E8\u4E2D\u826E\u516B\u5BAB\u914D\u751F\u95E8\u3001\u5929\u4EFB\u661F\uFF0C\u4E3A\u6C42\u8D22\u7F6E\u4EA7\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u4E11\u4F4D\u4E3A\u5927\u516D\u58EC'\u5927\u5409'\uFF0C\u5BC5\u4F4D\u4E3A'\u529F\u66F9'\u3002\u5927\u5409\u4E3B\u5409\u5E86\u5B98\u8FD0\u3001\u7530\u4EA7\u5B85\u57FA\u3001\u571F\u5730\u575F\u5893\u3001\u5A5A\u59FB\u548C\u5408\u3002\u5BC5\u4F4D\u529F\u66F9\u4E3B\u5B98\u540F\u529F\u540D\u3001\u5EFA\u529F\u7ACB\u4E1A\u3001\u6587\u4E66\u89C4\u5212\u3001\u8349\u521B\u7B79\u5EFA\u3002\u826E\u516B\u5BAB\u517C\u6709\u5927\u5409\u7684\u7530\u4EA7\u5409\u5E86\u4E0E\u529F\u66F9\u7684\u529F\u540D\u5EFA\u6811\u2014\u2014\u6B64\u5BAB\u914D\u751F\u95E8\u6C42\u8D22\u5927\u5409\uFF0C\u5927\u5409\u7684\u7530\u4EA7\u4E4B\u8C61\u4E0E\u751F\u95E8\u5B8C\u7F8E\u547C\u5E94\uFF0C\u529F\u66F9\u7684\u529F\u540D\u4E4B\u6027\u4F7F\u826E\u5BAB\u65E2\u4E3B\u8D22\u5BCC\u4E5F\u4E3B\u4E8B\u4E1A\u5EFA\u6811",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u963B\u6B62\u3001\u7B49\u5F85\u3001\u5B58\u50A8\u3001\u5B88\u536B\u3001\u9759\u6B62\u3001\u56FA\u5B9A\u3001\u575A\u5B9E\u3001\u505C\u6B62\u3001\u8DEF\u5F84\u3001\u6B62\u6B65\u3001\u4E0D\u52A8\u4EA7\u3001\u95E8\u6237\u3001\u529F\u540D\u3001\u5EFA\u6811",
        \u5929\u65F6: "\u4E91\u96FE\u3001\u5C71\u5C9A\u3001\u65E9\u6625\u3001\u8584\u96FE\u65F6\u8282\u3001\u5BD2\u6C14\u3001\u51AC\u672B\u6625\u521D",
        \u5730\u7406: "\u5C71\u5730\u3001\u4E18\u9675\u3001\u53F0\u9636\u3001\u95E8\u53E3\u3001\u4ED3\u5E93\u3001\u94F6\u884C\u3001\u5824\u575D\u3001\u5899\u58C1\u3001\u5BFA\u5E99\u3001\u5173\u53E3\u3001\u5B98\u5E9C\u3001\u4E66\u9662",
        \u4EBA\u7269: "\u5C11\u7537\u3001\u50E7\u4EBA\u3001\u5B88\u536B\u3001\u95E8\u536B\u3001\u4FDD\u5B89\u3001\u5C71\u6C11\u3001\u7EE7\u627F\u8005\u3001\u77FF\u5DE5\u3001\u5B98\u540F\u3001\u89C4\u5212\u5E08",
        \u6027\u60C5: "\u6C89\u7A33\u56FA\u6267\u3001\u5B89\u5206\u5B88\u5DF1\u3001\u8E0F\u5B9E\u7A33\u91CD\u3001\u575A\u5B9A\u4E0D\u79FB\u3001\u4FDD\u5B88\u8C28\u614E\u3001\u77E5\u6B62\u800C\u6B62\u3001\u6709\u5EFA\u8BBE\u6027",
        \u5F62\u6001: "\u8EAB\u6750\u6566\u539A\u3001\u9762\u9EC4\u65B9\u6B63\u3001\u6B65\u6001\u7A33\u91CD\u3001\u624B\u6307\u7C97\u5927",
        \u4EBA\u4F53: "\u624B\u6307\u3001\u5173\u8282\u3001\u80CC\u90E8\u3001\u9F3B\u5B50\u3001\u9AA8\u8282\u3001\u810A\u67F1",
        \u9759\u7269: "\u77F3\u5934\u3001\u9676\u5668\u3001\u5BB6\u5177\u3001\u95E8\u3001\u5899\u3001\u79EF\u6728\u3001\u7816\u74E6\u3001\u5C71\u8D27\u3001\u5B9D\u7389\u3001\u7530\u5951\u3001\u5730\u5951",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u68D5\u8272",
        \u65F6\u95F4: "\u51AC\u672B\u6625\u521D\u3001\u4E11\u5BC5\u6708\u3001\u519C\u5386\u6B63\u6708\u814A\u6708"
      }
    },
    "9": {
      \u540D\u79F0: "\u79BB\u4E5D\u5BAB",
      \u5366\u540D: "\u79BB",
      \u4E94\u884C: "\u706B",
      \u65B9\u4F4D: "\u5357",
      \u5730\u652F: ["\u5348"],
      \u5BB6\u5EAD: "\u4E2D\u5973",
      \u5366\u6027: "\u79BB\u4E3A\u706B\uFF0C\u4E3B\u5149\u660E\u9644\u4E3D\u3002\u79BB\u4E2D\u865A\uFF0C\u5916\u5B9E\u5185\u865A\u3002\u4E3D\u4E8E\u6B63\u9053\u5219\u5316\u5929\u4E0B\u3002\u4E94\u5473\u4E3A\u82E6\u3002\u5728\u4EBA\u4F53\u4E3B\u5FC3\u548C\u76EE\u3002\u5728\u5947\u95E8\u4E2D\u79BB\u4E5D\u5BAB\u914D\u666F\u95E8\u3001\u5929\u82F1\u661F\uFF0C\u4E3A\u6587\u91C7\u5149\u660E\u4E4B\u5BAB",
      \u516D\u58EC\u5C06\u795E: "\u5348\u4F4D\u4E3A\u5927\u516D\u58EC\u5341\u4E8C\u5C06\u4E2D\u7684'\u80DC\u5149'\u3002\u80DC\u5149\u4E3B\u5149\u660E\u6B63\u5927\u3001\u6587\u4E66\u544A\u72B6\u3001\u5B98\u8BBC\u8BC9\u8BBC\u3001\u6D88\u606F\u4FE1\u606F\u3001\u8003\u8BD5\u6587\u7AE0\u3002\u5348\u706B\u4E3A\u81F3\u9633\u4E4B\u4F4D\uFF0C\u65E5\u5230\u6B63\u5348\u4E07\u7269\u7686\u53EF\u89C1\uFF0C\u65E0\u53EF\u9041\u9003\u3002\u80DC\u5149\u5584\u4E8E\u7167\u4EAE\u4E00\u5207\u6697\u5904\u3001\u63ED\u793A\u771F\u76F8\u3002\u5728\u5947\u95E8\u4E2D\u79BB\u4E5D\u5BAB\u672C\u5C31\u914D\u666F\u95E8\u4E3B\u6587\u4E66\u4FE1\u606F\uFF0C\u80DC\u5149\u7684\u6587\u6848\u544A\u72B6\u4E4B\u6027\u66F4\u662F\u5F3A\u5316\u4E86\u79BB\u5BAB\u7684\u8003\u8BD5\u6587\u4E66\u5C5E\u6027\u2014\u2014\u6D4B\u8003\u8BD5\u3001\u6587\u4E66\u3001\u8BC9\u8BBC\u9996\u770B\u79BB\u4E5D\u5BAB",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5149\u660E\u3001\u7F8E\u4E3D\u3001\u6587\u5316\u3001\u4FE1\u606F\u3001\u8003\u8BD5\u3001\u6218\u4E89\u3001\u79BB\u522B\u3001\u9644\u4E3D\u3001\u7167\u8000\u3001\u660E\u5BDF\u3001\u865A\u540D\u3001\u6587\u4E66\u3001\u544A\u72B6\u3001\u63ED\u793A",
        \u5929\u65F6: "\u70C8\u65E5\u3001\u5F69\u8679\u3001\u95EA\u7535\u3001\u5E72\u65F1\u3001\u9177\u6691\u3001\u6B63\u5348\u3001\u9A84\u9633",
        \u5730\u7406: "\u7A91\u7089\u3001\u706F\u5854\u3001\u56FE\u4E66\u9986\u3001\u6CD5\u9662\u3001\u6BBF\u5802\u3001\u5F71\u9662\u3001\u9AD8\u5904\u660E\u4EAE\u5904\u3001\u5357\u65B9\u3001\u5267\u9662\u3001\u8003\u573A",
        \u4EBA\u7269: "\u4E2D\u5973\u3001\u6587\u4EBA\u3001\u519B\u4EBA\u3001\u753B\u5BB6\u3001\u7F8E\u4EBA\u3001\u6D88\u9632\u5458\u3001\u6CD5\u5B98\u3001\u68C0\u5BDF\u5B98\u3001\u8003\u751F\u3001\u7F16\u8F91\u3001\u544A\u72B6\u8005",
        \u6027\u60C5: "\u5149\u660E\u78CA\u843D\u3001\u70ED\u60C5\u5954\u653E\u3001\u6025\u8E81\u6613\u6012\u3001\u597D\u9762\u5B50\u3001\u5584\u4E8E\u8868\u73B0\u3001\u6CE8\u91CD\u5916\u8868\u3001\u865A\u8363\u5FC3\u5F3A",
        \u5F62\u6001: "\u9762\u7EA2\u53E3\u9614\u3001\u8EAB\u6750\u7EA4\u79C0\u3001\u773C\u795E\u660E\u4EAE",
        \u4EBA\u4F53: "\u5FC3\u810F\u3001\u773C\u775B\u3001\u5C0F\u80A0\u3001\u8840\u538B\u3001\u8840\u6DB2\u3001\u89C6\u529B",
        \u9759\u7269: "\u6587\u4E66\u3001\u5B57\u753B\u3001\u4E66\u7C4D\u3001\u8BC1\u4EF6\u3001\u773C\u955C\u3001\u706F\u5177\u3001\u706B\u5668\u3001\u7535\u5668\u3001\u5316\u5986\u54C1\u3001\u8BD5\u5377\u3001\u8BC9\u72B6",
        \u8272\u5F69: "\u7EA2\u8272\u3001\u7D2B\u8272\u3001\u6A59\u8272",
        \u65F6\u95F4: "\u590F\u5B63\u3001\u5348\u6708\u3001\u5348\u65E5\u3001\u5348\u65F6\u3001\u519C\u5386\u4E94\u6708\u3001\u6B63\u5348"
      }
    }
  };

  // src/data/shi_er_shen_jiang.json
  var shi_er_shen_jiang_default = {
    \u5B50: {
      \u5C06\u540D: "\u795E\u540E",
      \u5730\u652F: "\u5B50",
      \u4E94\u884C: "\u6C34",
      \u65B9\u4F4D: "\u5317\u65B9",
      \u9634\u9633: "\u9633",
      \u65F6\u8FB0: "\u5B50\u65F6\uFF0823:00-01:00\uFF09",
      \u6708\u4EE4: "\u5341\u4E00\u6708\uFF08\u4EF2\u51AC\uFF09",
      \u672C\u4E49: "\u795E\u540E\u8005\uFF0C\u5929\u540E\u4E4B\u795E\u4E5F\u3002\u5B50\u6C34\u5C45\u5317\u65B9\u6B63\u4F4D\uFF0C\u4E3A\u81F3\u9634\u4E4B\u6781\uFF0C\u4E07\u7269\u5F52\u85CF\u4E8E\u6B64\u800C\u540E\u65B0\u751F\u3002\u5B50\u4E3A\u9F20\uFF0C\u7075\u5DE7\u5584\u85CF\uFF0C\u663C\u4F0F\u591C\u51FA\u3002\u795E\u540E\u4E3A\u9634\u4E2D\u4E4B\u9634\u3001\u540E\u5BAB\u4E4B\u795E\uFF0C\u4E3B\u6697\u4E2D\u884C\u4E8B\u3001\u5973\u4EBA\u9634\u79C1\u3001\u60C5\u611F\u79D8\u5BC6",
      \u6027\u8D28: "\u9634\u67D4\u6697\u6627",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u9634\u79C1\u6697\u6627\u3001\u540E\u5BAB\u5973\u4EBA\u3001\u67D4\u987A\u7384\u5999\u3001\u6697\u4E2D\u4EA4\u6613\u3001\u79D8\u5BC6\u60C5\u4E8B\u3001\u9690\u85CF\u3001\u5F52\u85CF\u3001\u6F5C\u4F0F\u3001\u5ABE\u5408\u3001\u6B3A\u9A97\u3001\u6027\u4E8B",
        \u5929\u65F6: "\u6DF1\u591C\u3001\u51AC\u81F3\u524D\u540E\u3001\u5927\u96EA\u3001\u4E25\u5BD2\u3001\u5B50\u591C\u3001\u6708\u9ED1\u98CE\u9AD8",
        \u5730\u7406: "\u5317\u65B9\u3001\u6C34\u8FB9\u3001\u6697\u5904\u3001\u540E\u5BAB\u3001\u95FA\u623F\u3001\u6D74\u5BA4\u3001\u5730\u4E0B\u3001\u9634\u6697\u6F6E\u6E7F\u5904\u3001\u98CE\u6708\u573A\u6240",
        \u4EBA\u7269: "\u5987\u5973\u3001\u59BE\u3001\u60C5\u5987\u3001\u5993\u5973\u3001\u6697\u604B\u8005\u3001\u540E\u5BAB\u5AD4\u5983\u3001\u63A5\u751F\u5A46\u3001\u5A92\u5A46\u3001\u9634\u8C0B\u8005\u3001\u6697\u63A2",
        \u6027\u60C5: "\u9634\u67D4\u5584\u53D8\u3001\u5584\u4E8E\u9690\u85CF\u3001\u591A\u60C5\u5584\u611F\u3001\u66A7\u6627\u4E0D\u660E\u3001\u5584\u4E8E\u4F2A\u88C5\u3001\u5FC3\u601D\u7F1C\u5BC6\u3001\u4F9D\u9644\u6500\u9644",
        \u5F62\u6001: "\u9762\u9ED1\u3001\u5A07\u5C0F\u3001\u7709\u6E05\u76EE\u79C0\u3001\u67D4\u5F31\u591A\u59FF\u3001\u58F0\u97F3\u8F7B\u67D4",
        \u4EBA\u4F53: "\u80BE\u810F\u3001\u5B50\u5BAB\u3001\u8180\u80F1\u3001\u8033\u6735\u3001\u6CCC\u5C3F\u7CFB\u7EDF\u3001\u751F\u6B96\u7CFB\u7EDF\u3001\u8840\u6DB2",
        \u9759\u7269: "\u9996\u9970\u3001\u73CD\u73E0\u3001\u5316\u5986\u54C1\u3001\u4E1D\u5E26\u3001\u60C5\u4E66\u3001\u80ED\u8102\u6C34\u7C89\u3001\u6697\u9501\u3001\u591C\u660E\u73E0",
        \u52A8\u7269: "\u9F20\u3001\u8759\u8760\u3001\u6C34\u751F\u52A8\u7269\u3001\u591C\u884C\u52A8\u7269",
        \u8272\u5F69: "\u9ED1\u8272\u3001\u7384\u8272\u3001\u6DF1\u84DD\u8272",
        \u6570\u5B57: "\u4E00\u3001\u516D",
        \u5176\u5B83: "\u795E\u540E\u4E3B\u9634\u79C1\u5973\u4EBA\u4E4B\u4E8B\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u66A7\u6627\u60C5\u4E8B\u3001\u5973\u6027\u8D35\u4EBA\u6697\u52A9\u3002\u6D4B\u5A5A\u59FB\u770B\u795E\u540E\uFF0C\u6D4B\u6697\u4E8B\u770B\u795E\u540E\u65B9\u4F4D\u3002\u5B50\u53C8\u4E3A\u9F20\uFF0C\u4E3B\u7A83\u76D7\u6697\u5077"
      }
    },
    \u4E11: {
      \u5C06\u540D: "\u5927\u5409",
      \u5730\u652F: "\u4E11",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E1C\u5317\uFF08\u504F\u5317\uFF09",
      \u9634\u9633: "\u9634",
      \u65F6\u8FB0: "\u4E11\u65F6\uFF0801:00-03:00\uFF09",
      \u6708\u4EE4: "\u5341\u4E8C\u6708\uFF08\u5B63\u51AC\uFF09",
      \u672C\u4E49: "\u5927\u5409\u8005\uFF0C\u5409\u5E86\u4E4B\u795E\u4E5F\u3002\u4E11\u571F\u5C45\u4E1C\u5317\uFF0C\u4E3A\u91D1\u4E4B\u4F59\u6C14\u3001\u6C34\u4E4B\u5E93\u3002\u4E11\u4E3A\u725B\uFF0C\u52E4\u52B3\u8E0F\u5B9E\uFF0C\u4EFB\u91CD\u9053\u8FDC\u3002\u5927\u5409\u4E3A\u571F\u5FB7\u4E4B\u795E\uFF0C\u4E3B\u5409\u5E86\u5B89\u7A33\u3001\u7530\u4EA7\u5B85\u57FA\u3001\u571F\u5730\u575F\u5893\u3001\u5A5A\u59FB\u548C\u5408",
      \u6027\u8D28: "\u5409\u5E86\u5B89\u7A33",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5409\u5E86\u3001\u7530\u4EA7\u3001\u5B85\u57FA\u3001\u575F\u5893\u3001\u5A5A\u59FB\u548C\u5408\u3001\u5B89\u7A33\u3001\u50A8\u84C4\u3001\u5FCD\u8010\u3001\u505C\u6EDE\u3001\u9634\u6697\u3001\u51B0\u51BB\u3001\u5951\u7EA6",
        \u5929\u65F6: "\u9634\u51B7\u3001\u971C\u51BB\u3001\u51B0\u96EA\u521D\u878D\u3001\u5927\u5BD2\u3001\u5C0F\u5BD2\u3001\u9686\u51AC\u5C06\u5C3D",
        \u5730\u7406: "\u7530\u5730\u3001\u575F\u5893\u3001\u77FF\u5C71\u3001\u94F6\u884C\u3001\u4ED3\u5E93\u3001\u5730\u4E0B\u5BA4\u3001\u4E1C\u5317\u65B9\u504F\u5317\u3001\u5BFA\u5E99\u3001\u7262\u623F",
        \u4EBA\u7269: "\u519C\u6C11\u3001\u957F\u8F88\u3001\u5BE1\u5987\u3001\u8D22\u4E3B\u3001\u5730\u4E3B\u3001\u77FF\u5DE5\u3001\u770B\u5893\u4EBA\u3001\u4FDD\u7BA1\u5458\u3001\u548C\u4E8B\u4F6C",
        \u6027\u60C5: "\u5FE0\u539A\u8001\u5B9E\u3001\u8E0F\u5B9E\u52E4\u52B3\u3001\u5FCD\u8FB1\u8D1F\u91CD\u3001\u4FDD\u5B88\u56FA\u6267\u3001\u6C89\u9ED8\u4E0D\u8BED\u3001\u5584\u4E8E\u79EF\u7D2F",
        \u5F62\u6001: "\u9762\u9EC4\u4F53\u58EE\u3001\u52A8\u4F5C\u8FDF\u7F13\u3001\u8EAB\u6750\u6566\u539A\u3001\u6B65\u6001\u6C89\u91CD",
        \u4EBA\u4F53: "\u813E\u810F\u3001\u817F\u90E8\u3001\u819D\u76D6\u3001\u76AE\u80A4\u3001\u808C\u8089",
        \u9759\u7269: "\u7530\u5951\u3001\u5730\u5951\u3001\u571F\u4EA7\u54C1\u3001\u7CAE\u98DF\u3001\u76D0\u3001\u77FF\u77F3\u3001\u7816\u74E6\u3001\u74F7\u5668\u3001\u91D1\u94F6",
        \u52A8\u7269: "\u725B\u3001\u8717\u725B\u3001\u9646\u5730\u722C\u884C\u7C7B",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272",
        \u6570\u5B57: "\u4E94\u3001\u5341",
        \u5176\u5B83: "\u5927\u5409\u4E3B\u5409\u5E86\u7530\u4EA7\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u7530\u4EA7\u7F6E\u4E1A\u3001\u559C\u5E86\u4E4B\u4E8B\u3002\u6D4B\u623F\u4EA7\u770B\u5927\u5409\uFF0C\u6D4B\u575F\u5730\u9634\u5B85\u4EA6\u770B\u5927\u5409\u3002\u5927\u5409\u53C8\u4E3B\u5A5A\u5AC1\u548C\u5408"
      }
    },
    \u5BC5: {
      \u5C06\u540D: "\u529F\u66F9",
      \u5730\u652F: "\u5BC5",
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C\u5317\uFF08\u504F\u4E1C\uFF09",
      \u9634\u9633: "\u9633",
      \u65F6\u8FB0: "\u5BC5\u65F6\uFF0803:00-05:00\uFF09",
      \u6708\u4EE4: "\u6B63\u6708\uFF08\u5B5F\u6625\uFF09",
      \u672C\u4E49: "\u529F\u66F9\u8005\uFF0C\u529F\u5FB7\u66F9\u63BE\u4E4B\u5B98\u4E5F\u3002\u5BC5\u6728\u4E3A\u4E09\u9633\u4E4B\u59CB\u3001\u4E07\u7269\u840C\u53D1\u4E4B\u4F4D\u3002\u5BC5\u4E3A\u864E\uFF0C\u5A01\u731B\u6709\u529B\u3002\u529F\u66F9\u4E3A\u6728\u5FB7\u4E4B\u795E\uFF0C\u4E3B\u5B98\u540F\u529F\u540D\u3001\u5EFA\u529F\u7ACB\u4E1A\u3001\u5B98\u5E9C\u6587\u6848\u3001\u8349\u521B\u5F00\u7AEF\u3002\u5BC5\u4E3A\u7532\u6728\u957F\u751F\u4E4B\u5730\uFF0C\u4E3B\u751F\u53D1\u4E4B\u529B",
      \u6027\u8D28: "\u529F\u540D\u5EFA\u6811",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u529F\u540D\u3001\u5B98\u540F\u3001\u5EFA\u529F\u7ACB\u4E1A\u3001\u8349\u521B\u7B79\u5EFA\u3001\u89C4\u5212\u542F\u52A8\u3001\u6587\u4E66\u6848\u5377\u3001\u4ED5\u9014\u5347\u8FC1\u3001\u529F\u52CB\u3001\u65B0\u751F\u3001\u840C\u53D1\u3001\u5F00\u59CB",
        \u5929\u65F6: "\u6625\u96F7\u521D\u52A8\u3001\u7ACB\u6625\u3001\u96E8\u6C34\u3001\u4E07\u7269\u840C\u53D1\u3001\u6668\u66E6\u5FAE\u5149\u3001\u4E1C\u65B9\u65E2\u767D",
        \u5730\u7406: "\u5B98\u5E9C\u3001\u653F\u5E9C\u673A\u5173\u3001\u6587\u4E66\u673A\u6784\u3001\u529E\u516C\u697C\u3001\u6863\u6848\u9986\u3001\u6797\u573A\u3001\u4E1C\u5317\u504F\u4E1C\u3001\u4E66\u9662\u3001\u89C4\u5212\u9662",
        \u4EBA\u7269: "\u5B98\u5458\u3001\u516C\u52A1\u5458\u3001\u521B\u4E1A\u8005\u3001\u89C4\u5212\u5E08\u3001\u7B2C\u4E00\u4EFB\u5F00\u62D3\u8005\u3001\u5C06\u519B\u3001\u529F\u81E3\u3001\u516C\u5B89",
        \u6027\u60C5: "\u6709\u9B44\u529B\u3001\u6562\u4E8E\u5F00\u62D3\u3001\u6B63\u76F4\u5A01\u731B\u3001\u96F7\u5389\u98CE\u884C\u3001\u6709\u5EFA\u8BBE\u6027\u3001\u8349\u521B\u7CBE\u795E",
        \u5F62\u6001: "\u8EAB\u6750\u9AD8\u5927\u3001\u9762\u8272\u9752\u767D\u3001\u76EE\u5149\u5A01\u4E25\u3001\u4E3E\u6B62\u7AEF\u6B63\u3001\u58F0\u5982\u6D2A\u949F",
        \u4EBA\u4F53: "\u809D\u3001\u80C6\u3001\u7B4B\u3001\u624B\u3001\u56DB\u80A2\u3001\u6BDB\u53D1",
        \u9759\u7269: "\u6587\u6848\u3001\u89C4\u5212\u56FE\u3001\u516C\u6587\u3001\u5370\u7AE0\u3001\u6728\u5236\u54C1\u3001\u5BB6\u5177\u3001\u836F\u6750\u3001\u82B1\u6728",
        \u52A8\u7269: "\u864E\u3001\u732B\u79D1\u52A8\u7269",
        \u8272\u5F69: "\u9752\u8272\u3001\u7EFF\u8272",
        \u6570\u5B57: "\u4E09\u3001\u516B",
        \u5176\u5B83: "\u529F\u66F9\u4E3B\u529F\u540D\u4ED5\u9014\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u5347\u8FC1\u4E4B\u8C61\u3001\u5EFA\u529F\u4E4B\u673A\u3002\u5728\u5947\u95E8\u4E2D\u7678\u5373\u7532\u5BC5\uFF0C\u529F\u66F9\u7684\u8349\u521B\u4E4B\u529B\u6697\u793A\u7EDD\u5904\u9022\u751F\u3002\u6D4B\u4E8B\u4E1A\u770B\u529F\u66F9\uFF0C\u6D4B\u529F\u540D\u5EFA\u6811\u770B\u529F\u66F9\u65B9\u4F4D"
      }
    },
    \u536F: {
      \u5C06\u540D: "\u592A\u51B2",
      \u5730\u652F: "\u536F",
      \u4E94\u884C: "\u6728",
      \u65B9\u4F4D: "\u4E1C\u65B9",
      \u9634\u9633: "\u9634",
      \u65F6\u8FB0: "\u536F\u65F6\uFF0805:00-07:00\uFF09",
      \u6708\u4EE4: "\u4E8C\u6708\uFF08\u4EF2\u6625\uFF09",
      \u672C\u4E49: "\u592A\u51B2\u8005\uFF0C\u51B2\u548C\u4E4B\u6C14\u4E5F\u3002\u536F\u6728\u4E3A\u4EF2\u6625\u4E4B\u6708\uFF0C\u8349\u6728\u8302\u76DB\u3001\u9633\u6C14\u51B2\u53D1\u3002\u536F\u4E3A\u5154\uFF0C\u5584\u4E8E\u5954\u8D70\u51FA\u5165\u3002\u592A\u51B2\u4E3B\u51FA\u884C\u8FDC\u884C\u3001\u95E8\u6237\u51FA\u5165\u3001\u8F66\u9A6C\u4EA4\u901A\u3001\u8E81\u52A8\u4E0D\u5B89\u3002\u592A\u51B2\u5584\u52A8\u4E0D\u5584\u9759\uFF0C\u6240\u4E34\u4E4B\u65B9\u4E3B\u6709\u6765\u5F80\u51FA\u5165\u4E4B\u4E8B",
      \u6027\u8D28: "\u5954\u884C\u51FA\u5165",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u51FA\u884C\u3001\u8FDC\u884C\u3001\u95E8\u6237\u51FA\u5165\u3001\u8F66\u9A6C\u4EA4\u901A\u3001\u4FE1\u4F7F\u3001\u8FC1\u79FB\u3001\u53D8\u52A8\u3001\u5954\u8D70\u3001\u8E81\u52A8\u3001\u51B2\u51FB\u3001\u5F80\u6765\u9891\u7E41\u3001\u65E5\u51FA",
        \u5929\u65F6: "\u6625\u98CE\u3001\u6E05\u6668\u65E5\u51FA\u3001\u6625\u5206\u3001\u4EF2\u6625\u3001\u548C\u98CE\u7EC6\u96E8\u3001\u96F7\u7535",
        \u5730\u7406: "\u9053\u8DEF\u3001\u95E8\u6237\u3001\u8F66\u7AD9\u3001\u673A\u573A\u3001\u6797\u836B\u9053\u3001\u4E1C\u65B9\u3001\u5927\u8DEF\u3001\u5E02\u573A\u3001\u4EA4\u901A\u8981\u9053",
        \u4EBA\u7269: "\u65C5\u884C\u8005\u3001\u4FE1\u4F7F\u3001\u9A7F\u5352\u3001\u53F8\u673A\u3001\u5FEB\u9012\u5458\u3001\u51FA\u5DEE\u8005\u3001\u95E8\u536B\u3001\u5916\u51FA\u4E4B\u4EBA\u3001\u5546\u8D29",
        \u6027\u60C5: "\u597D\u52A8\u4E0D\u5B89\u3001\u5584\u4E8E\u5954\u8D70\u3001\u6765\u53BB\u5306\u5FD9\u3001\u6025\u8E81\u51B2\u52A8\u3001\u6D3B\u6CFC\u597D\u52A8\u3001\u4E0D\u7518\u5BC2\u5BDE",
        \u5F62\u6001: "\u8EAB\u6750\u4FEE\u957F\u3001\u9762\u767D\u79C0\u6C14\u3001\u6B65\u4F10\u77EB\u5065\u3001\u884C\u52A8\u654F\u6377",
        \u4EBA\u4F53: "\u809D\u3001\u7B4B\u3001\u6307\u7532\u3001\u56DB\u80A2\u3001\u795E\u7ECF",
        \u9759\u7269: "\u8F66\u8F86\u3001\u8239\u53EA\u3001\u98DE\u673A\u3001\u95E8\u6247\u3001\u978B\u5C65\u3001\u4EA4\u901A\u5DE5\u5177\u3001\u4FE1\u4EF6\u3001\u5305\u88F9",
        \u52A8\u7269: "\u5154\u3001\u9E1F\u7C7B\u3001\u5584\u8DD1\u52A8\u7269",
        \u8272\u5F69: "\u78A7\u7EFF\u8272\u3001\u7FE0\u7EFF\u8272",
        \u6570\u5B57: "\u4E09\u3001\u516B",
        \u5176\u5B83: "\u592A\u51B2\u4E3B\u51FA\u884C\u53D8\u52A8\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u4EBA\u6765\u4EBA\u5F80\u3001\u51FA\u884C\u8FC1\u79FB\u4E4B\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u9707\u4E09\u5BAB\u5C5E\u536F\uFF0C\u592A\u51B2\u7279\u6027\u4E0E\u4F24\u95E8\u7684\u8FD0\u52A8\u5B8C\u5168\u543B\u5408\u2014\u2014\u6D4B\u51FA\u884C\u770B\u592A\u51B2"
      }
    },
    \u8FB0: {
      \u5C06\u540D: "\u5929\u7F61",
      \u5730\u652F: "\u8FB0",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u4E1C\u5357\uFF08\u504F\u4E1C\uFF09",
      \u9634\u9633: "\u9633",
      \u65F6\u8FB0: "\u8FB0\u65F6\uFF0807:00-09:00\uFF09",
      \u6708\u4EE4: "\u4E09\u6708\uFF08\u5B63\u6625\uFF09",
      \u672C\u4E49: "\u5929\u7F61\u8005\uFF0C\u5317\u6597\u4E03\u661F\u4E4B\u7F61\u6C14\u4E5F\u3002\u8FB0\u4E3A\u6C34\u5E93\u3001\u9F99\u4E4B\u672C\u6C14\u3001\u5929\u7F61\u4E4B\u4F4D\u3002\u5982\u5317\u6597\u626B\u8361\u3001\u7F61\u6C14\u51CC\u5389\uFF0C\u521A\u731B\u65E0\u6BD4\u3002\u5929\u7F61\u4E3B\u5211\u72F1\u6218\u6597\u3001\u6597\u8BBC\u4E89\u7ADE\u3001\u521A\u731B\u5F3A\u608D\u3001\u7834\u574F\u529B\u6781\u5F3A\u3002\u8FB0\u53C8\u4E3A\u5929\u95E8\u3001\u5929\u7262\uFF0C\u53C8\u4E3B\u533B\u5DEB\u535C\u7B6E",
      \u6027\u8D28: "\u521A\u731B\u6218\u6597",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6218\u6597\u3001\u4E89\u8BBC\u3001\u5211\u72F1\u3001\u5BA1\u5224\u3001\u521A\u731B\u3001\u7834\u574F\u3001\u626B\u8361\u3001\u533B\u535C\u3001\u7384\u5B66\u3001\u9F99\u3001\u5929\u7F61\u3001\u9510\u6C14\u3001\u5317\u6597\u3001\u6743\u5A01\u3001\u6B63\u4E49",
        \u5929\u65F6: "\u66B4\u98CE\u9AA4\u96E8\u3001\u96F7\u7535\u4EA4\u52A0\u3001\u98D3\u98CE\u3001\u9F99\u5377\u98CE\u3001\u6E05\u660E\u65F6\u8282\u3001\u6625\u672B\u6C14\u8C61\u7A81\u53D8",
        \u5730\u7406: "\u6CD5\u9662\u3001\u6218\u573A\u3001\u519B\u4E8B\u57FA\u5730\u3001\u5211\u573A\u3001\u533B\u9662\u3001\u9053\u89C2\u3001\u5BFA\u5E99\u3001\u9F99\u8109\u3001\u4E1C\u5357\u504F\u4E1C\u3001\u6C9F\u58D1",
        \u4EBA\u7269: "\u519B\u4EBA\u3001\u6CD5\u5B98\u3001\u5F8B\u5E08\u3001\u6218\u58EB\u3001\u68F1\u89D2\u5206\u660E\u4E4B\u4EBA\u3001\u533B\u751F\u3001\u5DEB\u5E08\u3001\u672F\u58EB\u3001\u9053\u58EB\u3001\u9F99\u864E\u4E4B\u4EBA",
        \u6027\u60C5: "\u521A\u731B\u597D\u6597\u3001\u6B63\u4E49\u51DB\u7136\u3001\u4E00\u5F80\u65E0\u524D\u3001\u4E0D\u754F\u5F3A\u66B4\u3001\u5AC9\u6076\u5982\u4EC7\u3001\u5584\u6218\u80FD\u4E89\u3001\u6A2A\u884C\u9738\u9053",
        \u5F62\u6001: "\u5A01\u4E25\u3001\u9762\u65B9\u51F6\u5389\u3001\u58F0\u97F3\u6D2A\u4EAE\u3001\u76EE\u9732\u51F6\u5149\u3001\u6C14\u52BF\u903C\u4EBA",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u76AE\u80A4\u3001\u80F8\u90E8\u3001\u4E24\u808B",
        \u9759\u7269: "\u6B66\u5668\u3001\u9524\u5B50\u3001\u94FE\u6761\u3001\u76D1\u72F1\u7528\u5177\u3001\u533B\u7597\u5668\u68B0\u3001\u7F57\u76D8\u3001\u5366\u5177\u3001\u91D1\u5C5E\u5668\u5177",
        \u52A8\u7269: "\u9F99\u3001\u86DF\u9F99\u3001\u5927\u578B\u722C\u884C\u7C7B",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u571F\u8272\u3001\u6697\u9EC4",
        \u6570\u5B57: "\u4E94\u3001\u5341",
        \u5176\u5B83: "\u5929\u7F61\u4E3B\u5211\u8BBC\u6218\u6597\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u5B98\u53F8\u4E89\u8BBC\u3001\u66B4\u529B\u51B2\u7A81\u3002\u5728\u5947\u95E8\u4E2D\u58EC\u5373\u7532\u8FB0\uFF0C\u5929\u7F61\u4F7F\u58EC\u517C\u6709\u6218\u6597\u4E4B\u8C61\u3002\u5929\u7F61\u53C8\u4E3B\u533B\u535C\uFF0C\u6545\u4E34\u4E4B\u4EA6\u4E3B\u95EE\u533B\u95EE\u535C"
      }
    },
    \u5DF3: {
      \u5C06\u540D: "\u592A\u4E59",
      \u5730\u652F: "\u5DF3",
      \u4E94\u884C: "\u706B",
      \u65B9\u4F4D: "\u4E1C\u5357\uFF08\u504F\u5357\uFF09",
      \u9634\u9633: "\u9634",
      \u65F6\u8FB0: "\u5DF3\u65F6\uFF0809:00-11:00\uFF09",
      \u6708\u4EE4: "\u56DB\u6708\uFF08\u5B5F\u590F\uFF09",
      \u672C\u4E49: "\u592A\u4E59\u8005\uFF0C\u81F3\u5C0A\u4E4B\u795E\u4E5F\u3002\u5DF3\u706B\u4E3A\u9634\u706B\u4E4B\u59CB\u3001\u91D1\u957F\u751F\u4E4B\u4F4D\u3002\u5DF3\u4E3A\u86C7\uFF0C\u7075\u6D3B\u5584\u53D8\u3001\u80FD\u4F38\u80FD\u7F29\u3002\u592A\u4E59\u4E3B\u6587\u4E66\u4FE1\u606F\u3001\u9053\u8DEF\u53E3\u820C\u3001\u7076\u706B\u70DF\u5934\u3002\u592A\u4E59\u53C8\u4E3B\u8D35\u4EBA\u9AD8\u5B98\u3001\u5C0A\u8363\u663E\u8FBE",
      \u6027\u8D28: "\u6587\u4E66\u5C0A\u8D35",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6587\u4E66\u3001\u4FE1\u606F\u3001\u9053\u8DEF\u53E3\u820C\u3001\u7076\u706B\u3001\u5C0A\u8D35\u663E\u8FBE\u3001\u53D8\u5316\u7075\u6D3B\u3001\u873F\u8712\u66F2\u6298\u3001\u6587\u660E\u3001\u6559\u5316\u3001\u667A\u6167",
        \u5929\u65F6: "\u521D\u590F\u9633\u5149\u3001\u7ACB\u590F\u3001\u5C0F\u6EE1\u3001\u95F7\u70ED\u521D\u8D77\u3001\u6674\u7A7A",
        \u5730\u7406: "\u4E1C\u5357\u504F\u5357\u3001\u6587\u660E\u4E4B\u5730\u3001\u7076\u53F0\u65C1\u3001\u5F2F\u66F2\u5C0F\u8DEF\u3001\u86C7\u7A74\u3001\u53E4\u5239\u3001\u7089\u706B\u65C1",
        \u4EBA\u7269: "\u8D35\u4EBA\u3001\u9AD8\u5B98\u3001\u6587\u4EBA\u3001\u4FE1\u4F7F\u3001\u672F\u58EB\u3001\u901A\u7075\u8005\u3001\u86C7\u4E00\u822C\u7075\u6D3B\u4E4B\u4EBA\u3001\u7076\u795E\u3001\u53A8\u5E08",
        \u6027\u60C5: "\u7075\u6D3B\u5584\u53D8\u3001\u8DB3\u667A\u591A\u8C0B\u3001\u5584\u4E8E\u4F2A\u88C5\u3001\u80FD\u5C48\u80FD\u4F38\u3001\u534E\u4E3D\u5584\u8FA9\u3001\u5706\u6ED1\u4E16\u6545",
        \u5F62\u6001: "\u8EAB\u6750\u4FEE\u957F\u3001\u76EE\u5149\u7075\u52A8\u3001\u884C\u52A8\u654F\u6377\u3001\u58F0\u97F3\u6E05\u4EAE",
        \u4EBA\u4F53: "\u5FC3\u3001\u5C0F\u80A0\u3001\u7259\u9F7F\u3001\u9762\u90E8\u3001\u4E09\u7126",
        \u9759\u7269: "\u6587\u4E66\u3001\u4FE1\u4EF6\u3001\u7076\u5177\u3001\u70DF\u706B\u3001\u86C7\u5F62\u7269\u54C1\u3001\u4E1D\u7EF8\u3001\u9526\u7F0E",
        \u52A8\u7269: "\u86C7\u3001\u8725\u8734\u3001\u86AF\u8693",
        \u8272\u5F69: "\u7EA2\u8272\u3001\u6697\u7EA2\u8272",
        \u6570\u5B57: "\u4E8C\u3001\u4E03",
        \u5176\u5B83: "\u592A\u4E59\u4E3B\u6587\u4E66\u7076\u706B\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u6587\u4EF6\u4F20\u9012\u3001\u4FE1\u606F\u5230\u6765\u4E4B\u4E8B\u3002\u592A\u4E59\u53C8\u4E3B\u8D35\u4EBA\uFF0C\u4E34\u4E4B\u8D35\u4EBA\u73B0\u8EAB\u3002\u5DF3\u4E3A\u86C7\uFF0C\u4EA6\u4E3B\u5F2F\u66F2\u7F20\u7ED5\u3001\u873F\u8712\u66F2\u6298\u4E4B\u4E8B"
      }
    },
    \u5348: {
      \u5C06\u540D: "\u80DC\u5149",
      \u5730\u652F: "\u5348",
      \u4E94\u884C: "\u706B",
      \u65B9\u4F4D: "\u5357\u65B9",
      \u9634\u9633: "\u9633",
      \u65F6\u8FB0: "\u5348\u65F6\uFF0811:00-13:00\uFF09",
      \u6708\u4EE4: "\u4E94\u6708\uFF08\u4EF2\u590F\uFF09",
      \u672C\u4E49: "\u80DC\u5149\u8005\uFF0C\u65E5\u5230\u6B63\u5348\u3001\u5149\u660E\u81F3\u6781\u4E5F\u3002\u5348\u706B\u4E3A\u81F3\u9633\u4E4B\u4F4D\uFF0C\u4E07\u7269\u7686\u53EF\u7167\u89C1\uFF0C\u65E0\u53EF\u9041\u9003\u3002\u5348\u4E3A\u9A6C\uFF0C\u5954\u9A70\u8FC5\u901F\u3001\u5149\u660E\u78CA\u843D\u3002\u80DC\u5149\u4E3B\u5149\u660E\u6B63\u5927\u3001\u6587\u4E66\u544A\u72B6\u3001\u5B98\u8BBC\u8BC9\u8BBC\u3001\u6D88\u606F\u4FE1\u606F\u3001\u8003\u8BD5\u6587\u7AE0\u3002\u5584\u4E8E\u7167\u4EAE\u4E00\u5207\u6697\u5904\u3001\u63ED\u793A\u771F\u76F8",
      \u6027\u8D28: "\u5149\u660E\u6587\u4E66",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5149\u660E\u6B63\u5927\u3001\u6587\u4E66\u544A\u72B6\u3001\u5B98\u8BBC\u8BC9\u8BBC\u3001\u6D88\u606F\u4FE1\u606F\u3001\u8003\u8BD5\u6587\u7AE0\u3001\u63ED\u9732\u771F\u76F8\u3001\u516C\u5F00\u5BA1\u5224\u3001\u6B63\u5348\u3001\u6781\u76DB\u3001\u540D\u58F0",
        \u5929\u65F6: "\u70C8\u65E5\u6B63\u5348\u3001\u590F\u81F3\u3001\u8292\u79CD\u3001\u9177\u6691\u3001\u9A84\u9633\u4F3C\u706B\u3001\u70C8\u7130",
        \u5730\u7406: "\u5357\u65B9\u3001\u671D\u9633\u5904\u3001\u6CD5\u5EAD\u3001\u8003\u573A\u3001\u8BB2\u5802\u3001\u5E7F\u573A\u3001\u660E\u4EAE\u4E4B\u5904\u3001\u56FE\u4E66\u9986",
        \u4EBA\u7269: "\u6587\u4EBA\u3001\u8003\u751F\u3001\u6CD5\u5B98\u3001\u8BBC\u5E08\u3001\u544A\u72B6\u8005\u3001\u4FE1\u4F7F\u3001\u660E\u661F\u3001\u516C\u4F17\u4EBA\u7269\u3001\u7F16\u8F91\u3001\u8BB0\u8005",
        \u6027\u60C5: "\u5149\u660E\u78CA\u843D\u3001\u6025\u8E81\u6FC0\u70C8\u3001\u5584\u4E8E\u8868\u8FBE\u3001\u7231\u51FA\u98CE\u5934\u3001\u76F4\u7387\u5766\u8361\u3001\u4E0D\u754F\u6743\u52BF",
        \u5F62\u6001: "\u9762\u7EA2\u6709\u5149\u3001\u8EAB\u6750\u5065\u7F8E\u3001\u76EE\u5149\u70AF\u70AF\u3001\u4EEA\u8868\u5802\u5802",
        \u4EBA\u4F53: "\u5FC3\u810F\u3001\u773C\u775B\u3001\u8840\u6DB2\u3001\u5C0F\u80A0\u3001\u89C6\u529B\u3001\u8840\u538B",
        \u9759\u7269: "\u6587\u4E66\u3001\u8BC9\u72B6\u3001\u8BD5\u5377\u3001\u8BC1\u4EF6\u3001\u4FE1\u4EF6\u3001\u706F\u5177\u3001\u706B\u5668\u3001\u65D7\u5E1C\u3001\u516C\u544A",
        \u52A8\u7269: "\u9A6C\u3001\u9E7F",
        \u8272\u5F69: "\u7EA2\u8272\u3001\u7D2B\u8272\u3001\u6A59\u8272",
        \u6570\u5B57: "\u4E8C\u3001\u4E03",
        \u5176\u5B83: "\u80DC\u5149\u4E3B\u6587\u4E66\u5149\u660E\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u6D88\u606F\u4F20\u8FBE\u3001\u6587\u4E66\u5230\u6765\u3002\u6D4B\u8003\u8BD5\u770B\u80DC\u5149\uFF0C\u6D4B\u5B98\u8BBC\u770B\u80DC\u5149\u3002\u5728\u5947\u95E8\u4E2D\u8F9B\u5373\u7532\u5348\uFF0C\u80DC\u5149\u4F7F\u8F9B\u517C\u6709\u5149\u660E\u5BA1\u5224\u4E4B\u8C61"
      }
    },
    \u672A: {
      \u5C06\u540D: "\u5C0F\u5409",
      \u5730\u652F: "\u672A",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u897F\u5357\uFF08\u504F\u5357\uFF09",
      \u9634\u9633: "\u9634",
      \u65F6\u8FB0: "\u672A\u65F6\uFF0813:00-15:00\uFF09",
      \u6708\u4EE4: "\u516D\u6708\uFF08\u5B63\u590F\uFF09",
      \u672C\u4E49: "\u5C0F\u5409\u8005\uFF0C\u5409\u5584\u4E4B\u5C0F\u795E\u4E5F\u3002\u672A\u571F\u5C45\u897F\u5357\uFF0C\u4E3A\u6728\u4E4B\u5893\u5E93\u3002\u672A\u4E3A\u7F8A\uFF0C\u6E29\u987A\u548C\u5584\u3001\u7FA4\u5C45\u76F8\u4F9D\u3002\u5C0F\u5409\u4E3B\u5A5A\u59FB\u559C\u5E86\u3001\u5987\u4EBA\u4E4B\u4E8B\u3001\u9152\u98DF\u5BB4\u4F1A\u3001\u548C\u987A\u5409\u5229\u3002\u51E1\u4E8B\u5C0F\u6709\u5409\u5E86\u4F46\u4E0D\u5982\u5927\u5409\u9686\u76DB",
      \u6027\u8D28: "\u5A5A\u59FB\u559C\u5E86",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u5A5A\u59FB\u3001\u559C\u5E86\u3001\u5BB4\u5E2D\u3001\u548C\u987A\u3001\u5409\u5229\u3001\u6E29\u987A\u3001\u5584\u826F\u3001\u9152\u98DF\u3001\u7948\u7977\u3001\u5987\u9053\u3001\u67D4\u987A\u3001\u5C0F\u559C\u3001\u548C\u5408",
        \u5929\u65F6: "\u590F\u672B\u79CB\u521D\u3001\u5C0F\u6691\u3001\u5927\u6691\u3001\u95F7\u70ED\u6F6E\u6E7F\u3001\u5348\u540E\u9634\u4E91",
        \u5730\u7406: "\u897F\u5357\u504F\u5357\u3001\u5A5A\u5E86\u573A\u6240\u3001\u5BB4\u4F1A\u5385\u3001\u9152\u5E97\u3001\u5BFA\u5E99\u3001\u7267\u573A\u3001\u7530\u95F4",
        \u4EBA\u7269: "\u59BB\u5B50\u3001\u5987\u5973\u3001\u65B0\u5A18\u3001\u53A8\u5E08\u3001\u9152\u4FDD\u3001\u6708\u8001\u3001\u548C\u4E8B\u4F6C\u3001\u6E29\u987A\u4E4B\u4EBA\u3001\u7F8A\u500C",
        \u6027\u60C5: "\u6E29\u987A\u5584\u826F\u3001\u548C\u6C14\u53EF\u4EB2\u3001\u4E0E\u4E16\u65E0\u4E89\u3001\u968F\u548C\u5927\u65B9\u3001\u5BB9\u5FCD\u9000\u8BA9\u3001\u5C0F\u5FC3\u7FFC\u7FFC",
        \u5F62\u6001: "\u9762\u9EC4\u67D4\u548C\u3001\u4F53\u6001\u4E30\u6EE1\u3001\u76EE\u5149\u6E29\u987A",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u8179\u90E8\u3001\u76AE\u80A4\u3001\u53E3\u8154",
        \u9759\u7269: "\u9152\u98DF\u3001\u7CD5\u70B9\u3001\u559C\u7CD6\u3001\u8BF7\u67EC\u3001\u5A5A\u4E66\u3001\u4E1D\u7EF8\u3001\u8863\u7269\u3001\u796D\u54C1",
        \u52A8\u7269: "\u7F8A\u3001\u5BB6\u79BD",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u8089\u8272",
        \u6570\u5B57: "\u4E94\u3001\u5341",
        \u5176\u5B83: "\u5C0F\u5409\u4E3B\u5A5A\u59FB\u5BB4\u5E2D\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u5A5A\u5AC1\u559C\u5E86\u3001\u9152\u98DF\u4E4B\u4E8B\u3002\u6D4B\u5A5A\u59FB\u770B\u5C0F\u5409\uFF0C\u6D4B\u5BB4\u8BF7\u770B\u5C0F\u5409\u3002\u5C0F\u5409\u4E3A\u5409\u5C06\u4F46\u529B\u91CF\u8F83\u5C0F\uFF0C\u4E3B\u5C0F\u6709\u6240\u6210"
      }
    },
    \u7533: {
      \u5C06\u540D: "\u4F20\u9001",
      \u5730\u652F: "\u7533",
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F\u5357\uFF08\u504F\u897F\uFF09",
      \u9634\u9633: "\u9633",
      \u65F6\u8FB0: "\u7533\u65F6\uFF0815:00-17:00\uFF09",
      \u6708\u4EE4: "\u4E03\u6708\uFF08\u5B5F\u79CB\uFF09",
      \u672C\u4E49: "\u4F20\u9001\u8005\uFF0C\u9A7F\u9012\u4F20\u9001\u4E4B\u795E\u4E5F\u3002\u7533\u91D1\u4E3A\u5764\u4F4D\u4E4B\u91D1\u3001\u6C34\u4E4B\u957F\u751F\u5730\u3002\u7533\u4E3A\u7334\uFF0C\u7075\u5DE7\u5584\u53D8\u3001\u5584\u4E8E\u6500\u63F4\u3002\u4F20\u9001\u4E3B\u8FC1\u79FB\u53D8\u52A8\u3001\u9053\u8DEF\u9A7F\u9012\u3001\u4FE1\u4F7F\u5FEB\u62A5\u3001\u8FDC\u884C\u51FA\u5DEE\u3002\u4F20\u9001\u5584\u4E8E\u4F20\u9012\u6D88\u606F\u3001\u53D8\u66F4\u4F4F\u6240\u3001\u6765\u56DE\u5954\u6CE2",
      \u6027\u8D28: "\u8FC1\u79FB\u4F20\u9012",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u8FC1\u79FB\u3001\u53D8\u52A8\u3001\u9053\u8DEF\u9A7F\u9012\u3001\u4FE1\u4F7F\u5FEB\u62A5\u3001\u8FDC\u884C\u51FA\u5DEE\u3001\u4F20\u9012\u6D88\u606F\u3001\u642C\u8FC1\u3001\u8FD0\u8F93\u3001\u7269\u6D41\u3001\u4F20\u64AD\u3001\u5954\u6CE2\u52B3\u788C\u3001\u901F\u5EA6",
        \u5929\u65F6: "\u7ACB\u79CB\u3001\u5904\u6691\u3001\u79CB\u98CE\u521D\u8D77\u3001\u91D1\u98CE\u9001\u723D\u3001\u5348\u540E\u897F\u98CE",
        \u5730\u7406: "\u897F\u5357\u504F\u897F\u3001\u9A7F\u7AD9\u3001\u8F66\u7AD9\u3001\u90AE\u5C40\u3001\u7269\u6D41\u4E2D\u5FC3\u3001\u673A\u573A\u3001\u9AD8\u901F\u516C\u8DEF\u3001\u4E2D\u8F6C\u7AD9",
        \u4EBA\u7269: "\u4FE1\u4F7F\u3001\u9A7F\u5352\u3001\u5FEB\u9012\u5458\u3001\u5916\u4EA4\u5B98\u3001\u65C5\u884C\u8005\u3001\u53F8\u673A\u3001\u642C\u8FD0\u5DE5\u3001\u8FDC\u884C\u5BA2\u3001\u51FA\u5DEE\u8005\u3001\u5546\u65C5",
        \u6027\u60C5: "\u5584\u4E8E\u5954\u8D70\u3001\u7075\u6D3B\u5584\u53D8\u3001\u4E0D\u5B89\u4E8E\u5BA4\u3001\u6765\u53BB\u5306\u5FD9\u3001\u5584\u4E8E\u4F20\u8FBE\u3001\u4EA4\u9645\u5E7F\u6CDB",
        \u5F62\u6001: "\u9762\u767D\u4F53\u5065\u3001\u884C\u52A8\u654F\u6377\u3001\u7075\u5DE7\u5584\u53D8",
        \u4EBA\u4F53: "\u80BA\u3001\u5927\u80A0\u3001\u9AA8\u9ABC\u3001\u7ECF\u7EDC",
        \u9759\u7269: "\u8F66\u8F86\u3001\u4E66\u4FE1\u3001\u5FEB\u9012\u3001\u5305\u88F9\u3001\u884C\u674E\u3001\u4EA4\u901A\u7968\u636E\u3001\u5730\u56FE\u3001\u901A\u8BAF\u5668\u6750",
        \u52A8\u7269: "\u7334\u3001\u733F",
        \u8272\u5F69: "\u767D\u8272\u3001\u94F6\u8272",
        \u6570\u5B57: "\u56DB\u3001\u4E5D",
        \u5176\u5B83: "\u4F20\u9001\u4E3B\u8FC1\u79FB\u5954\u6CE2\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u8FDC\u884C\u642C\u8FC1\u3001\u4FE1\u606F\u4F20\u9012\u4E4B\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u5E9A\u5373\u7532\u7533\uFF0C\u4F20\u9001\u4F7F\u5E9A\u517C\u6709\u9053\u8DEF\u53D8\u66F4\u4E4B\u8C61\u2014\u2014\u5E9A\u65E2\u662F\u963B\u9694\u4E5F\u662F\u53D8\u66F4\u3002\u6D4B\u51FA\u884C\u8FDC\u884C\u770B\u4F20\u9001"
      }
    },
    \u9149: {
      \u5C06\u540D: "\u4ECE\u9B41",
      \u5730\u652F: "\u9149",
      \u4E94\u884C: "\u91D1",
      \u65B9\u4F4D: "\u897F\u65B9",
      \u9634\u9633: "\u9634",
      \u65F6\u8FB0: "\u9149\u65F6\uFF0817:00-19:00\uFF09",
      \u6708\u4EE4: "\u516B\u6708\uFF08\u4EF2\u79CB\uFF09",
      \u672C\u4E49: "\u4ECE\u9B41\u8005\uFF0C\u91D1\u6C14\u7CBE\u534E\u4E5F\u3002\u9149\u91D1\u4E3A\u4EF2\u79CB\u4E4B\u4F4D\uFF0C\u4E07\u7269\u6536\u655B\u6210\u719F\u3002\u9149\u4E3A\u9E21\uFF0C\u6309\u65F6\u9E23\u557C\u3001\u7CBE\u786E\u6709\u5E8F\u3002\u4ECE\u9B41\u4E3B\u9634\u79C1\u9152\u8272\u3001\u5C11\u5973\u7F8E\u5987\u3001\u91D1\u94F6\u9996\u9970\u3001\u66A7\u6627\u60C5\u4E8B\u3002\u4ECE\u9B41\u5584\u4E8E\u793E\u4EA4\u5A31\u4E50\u3001\u6697\u4E2D\u7B79\u8C0B",
      \u6027\u8D28: "\u9152\u8272\u66A7\u6627",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u9634\u79C1\u3001\u9152\u8272\u3001\u66A7\u6627\u3001\u5C11\u5973\u7F8E\u5987\u3001\u91D1\u94F6\u9996\u9970\u3001\u4EAB\u4E50\u3001\u793E\u4EA4\u3001\u5E94\u916C\u3001\u6536\u83B7\u3001\u6210\u719F\u7CBE\u81F4\u3001\u88C5\u9970",
        \u5929\u65F6: "\u79CB\u5206\u3001\u767D\u9732\u3001\u91D1\u98CE\u3001\u9EC4\u660F\u65E5\u843D\u3001\u6708\u6717\u661F\u7A00\u3001\u79CB\u9AD8\u6C14\u723D",
        \u5730\u7406: "\u897F\u65B9\u3001\u9152\u697C\u3001\u6B4C\u5385\u3001\u7F8E\u5BB9\u9662\u3001\u73E0\u5B9D\u5E97\u3001\u591C\u603B\u4F1A\u3001\u5A31\u4E50\u573A\u6240\u3001\u91D1\u5E93",
        \u4EBA\u7269: "\u5C11\u5973\u3001\u7F8E\u5973\u3001\u6B4C\u5973\u3001\u9152\u4FDD\u3001\u7F8E\u5BB9\u5E08\u3001\u73E0\u5B9D\u5546\u3001\u60C5\u4EBA\u3001\u5993\u5973\u3001\u6697\u604B\u8005",
        \u6027\u60C5: "\u7231\u7F8E\u597D\u8272\u3001\u5584\u4E8E\u4EA4\u9645\u3001\u559C\u597D\u4EAB\u4E50\u3001\u7CBE\u81F4\u7EC6\u817B\u3001\u66A7\u6627\u4E0D\u6E05\u3001\u98CE\u6D41\u501C\u50A5",
        \u5F62\u6001: "\u9762\u767D\u5982\u7389\u3001\u5BB9\u8C8C\u59E3\u597D\u3001\u7A7F\u7740\u7CBE\u81F4\u3001\u58F0\u97F3\u6E05\u4EAE",
        \u4EBA\u4F53: "\u80BA\u3001\u53E3\u8154\u3001\u7259\u9F7F\u3001\u54BD\u5589\u3001\u53F3\u80C1",
        \u9759\u7269: "\u91D1\u94F6\u9996\u9970\u3001\u73E0\u5B9D\u3001\u7F8E\u9152\u3001\u5316\u5986\u54C1\u3001\u955C\u5B50\u3001\u526A\u5200\u3001\u9999\u6C34\u3001\u65F6\u88C5",
        \u52A8\u7269: "\u9E21\u3001\u51E4\u51F0",
        \u8272\u5F69: "\u767D\u8272\u3001\u91D1\u8272\u3001\u94F6\u767D\u8272",
        \u6570\u5B57: "\u56DB\u3001\u4E5D",
        \u5176\u5B83: "\u4ECE\u9B41\u4E3B\u9152\u8272\u793E\u4EA4\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u5BB4\u996E\u9152\u8272\u3001\u66A7\u6627\u60C5\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u5151\u4E03\u5BAB\u5C5E\u9149\uFF0C\u4ECE\u9B41\u7279\u6027\u4E0E\u60CA\u95E8\u7684\u5A31\u4E50\u5B8C\u5168\u543B\u5408\u3002\u6D4B\u611F\u60C5\u6843\u82B1\u770B\u4ECE\u9B41"
      }
    },
    \u620C: {
      \u5C06\u540D: "\u6CB3\u9B41",
      \u5730\u652F: "\u620C",
      \u4E94\u884C: "\u571F",
      \u65B9\u4F4D: "\u897F\u5317\uFF08\u504F\u897F\uFF09",
      \u9634\u9633: "\u9633",
      \u65F6\u8FB0: "\u620C\u65F6\uFF0819:00-21:00\uFF09",
      \u6708\u4EE4: "\u4E5D\u6708\uFF08\u5B63\u79CB\uFF09",
      \u672C\u4E49: "\u6CB3\u9B41\u8005\uFF0C\u5929\u6CB3\u4E4B\u9B41\u9996\u4E5F\u3002\u620C\u571F\u5C45\u897F\u5317\uFF0C\u4E3A\u706B\u4E4B\u5893\u5E93\u3001\u5929\u95E8\u534E\u76D6\u4E4B\u4F4D\u3002\u620C\u4E3A\u72D7\uFF0C\u5FE0\u8BDA\u5B88\u536B\u3001\u55C5\u89C9\u7075\u654F\u3002\u6CB3\u9B41\u4E3B\u7262\u72F1\u5211\u7F5A\u3001\u9634\u6697\u5E7D\u95ED\u3001\u575F\u5893\u5893\u5E93\u3001\u4E89\u8BBC\u5B98\u975E\u3002\u6CB3\u9B41\u4E3A\u9634\u4E2D\u4E4B\u9634\uFF0C\u6697\u4E2D\u76D1\u5BDF\u88C1\u65AD",
      \u6027\u8D28: "\u7262\u72F1\u5211\u7F5A",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u7262\u72F1\u3001\u5211\u7F5A\u3001\u4E89\u8BBC\u5B98\u975E\u3001\u575F\u5893\u5893\u5E93\u3001\u6697\u6666\u4E0D\u660E\u3001\u76D1\u5BDF\u3001\u5B88\u536B\u3001\u5FE0\u8BDA\u3001\u534E\u76D6\u3001\u4FEE\u884C\u3001\u5BFA\u9662\u3001\u50E7\u9053",
        \u5929\u65F6: "\u79CB\u672B\u3001\u5BD2\u9732\u3001\u971C\u964D\u3001\u5165\u591C\u3001\u9EC4\u660F\u66AE\u8272\u3001\u8083\u6740\u4E4B\u79CB\u5C06\u5C3D",
        \u5730\u7406: "\u897F\u5317\u504F\u897F\u3001\u76D1\u72F1\u3001\u6CD5\u9662\u3001\u575F\u573A\u3001\u5BFA\u5E99\u3001\u9053\u89C2\u3001\u57CE\u5899\u3001\u5173\u53E3\u3001\u54E8\u6240\u3001\u5B88\u536B\u4E4B\u5730",
        \u4EBA\u7269: "\u72F1\u5352\u3001\u6CD5\u5B98\u3001\u770B\u5B88\u3001\u5B88\u95E8\u4EBA\u3001\u50E7\u9053\u3001\u9690\u58EB\u3001\u5C38\u68C0\u8005\u3001\u7EAA\u68C0\u4EBA\u5458\u3001\u5FE0\u8BDA\u4E4B\u4EBA",
        \u6027\u60C5: "\u5FE0\u8BDA\u5B88\u536B\u3001\u5AC9\u6076\u5982\u4EC7\u3001\u56FA\u6267\u5014\u5F3A\u3001\u6697\u4E2D\u76D1\u5BDF\u3001\u4E0D\u82DF\u8A00\u7B11\u3001\u6267\u6CD5\u5982\u5C71",
        \u5F62\u6001: "\u9762\u9EC4\u65B9\u6B63\u3001\u4F53\u6001\u58EE\u5B9E\u3001\u76EE\u5149\u8B66\u60D5\u3001\u6B65\u6001\u6C89\u91CD",
        \u4EBA\u4F53: "\u813E\u80C3\u3001\u547D\u95E8\u3001\u53CC\u817F\u3001\u5173\u8282",
        \u9759\u7269: "\u67B7\u9501\u3001\u624B\u94D0\u3001\u8BC9\u72B6\u3001\u5893\u7891\u3001\u534E\u76D6\u3001\u7ECF\u5377\u3001\u4F5B\u5177",
        \u52A8\u7269: "\u72D7\u3001\u72FC",
        \u8272\u5F69: "\u9EC4\u8272\u3001\u6697\u9EC4\u8272",
        \u6570\u5B57: "\u4E94\u3001\u5341",
        \u5176\u5B83: "\u6CB3\u9B41\u4E3B\u7262\u72F1\u4E89\u8BBC\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u5B98\u53F8\u7262\u72F1\u3001\u4E89\u6267\u4E0D\u4F11\u4E4B\u4E8B\u3002\u5728\u5947\u95E8\u4E2D\u5DF1\u5373\u7532\u620C\uFF0C\u6CB3\u9B41\u5F3A\u5316\u5DF1\u4E3A\u5730\u6237\u5893\u5E93\u3002\u6D4B\u7262\u72F1\u770B\u6CB3\u9B41\uFF0C\u6D4B\u575F\u5730\u770B\u6CB3\u9B41"
      }
    },
    \u4EA5: {
      \u5C06\u540D: "\u767B\u660E",
      \u5730\u652F: "\u4EA5",
      \u4E94\u884C: "\u6C34",
      \u65B9\u4F4D: "\u897F\u5317\uFF08\u504F\u5317\uFF09",
      \u9634\u9633: "\u9634",
      \u65F6\u8FB0: "\u4EA5\u65F6\uFF0821:00-23:00\uFF09",
      \u6708\u4EE4: "\u5341\u6708\uFF08\u5B5F\u51AC\uFF09",
      \u672C\u4E49: "\u767B\u660E\u8005\uFF0C\u767B\u9AD8\u800C\u660E\u4E5F\uFF0C\u4EA6\u6697\u4E2D\u767B\u4E34\u660E\u5904\u4E4B\u610F\u3002\u4EA5\u6C34\u5C45\u897F\u5317\uFF0C\u4E3A\u5929\u95E8\u4E4B\u5C3D\u3001\u6C34\u4E4B\u751F\u65FA\u3002\u4EA5\u4E3A\u732A\uFF0C\u4EAB\u4E50\u5B89\u9038\u3001\u591A\u798F\u591A\u5BFF\u3002\u767B\u660E\u4E3B\u9634\u96E8\u6C34\u707E\u3001\u6697\u6627\u4E0D\u660E\u3001\u9690\u533F\u79C1\u60C5\u3001\u9152\u8272\u4E4B\u4E8B\u3002\u767B\u660E\u5584\u4E8E\u6697\u4E2D\u884C\u4E8B\u4F46\u53C8\u6E34\u671B\u5149\u660E",
      \u6027\u8D28: "\u6697\u6627\u9634\u96E8",
      \u4E07\u7269\u7C7B\u8C61: {
        \u6982\u5FF5: "\u6697\u6627\u3001\u9634\u96E8\u3001\u6C34\u707E\u3001\u9690\u533F\u79C1\u60C5\u3001\u9152\u8272\u4E4B\u4E8B\u3001\u591C\u884C\u3001\u6697\u4E2D\u6C42\u660E\u3001\u5B55\u80B2\u3001\u4EAB\u4E50\u3001\u5B89\u9038\u3001\u798F\u62A5\u3001\u6697\u4E2D\u79EF\u5FB7",
        \u5929\u65F6: "\u9634\u96E8\u8FDE\u7EF5\u3001\u7ACB\u51AC\u3001\u5C0F\u96EA\u3001\u51AC\u591C\u6F2B\u6F2B\u3001\u5927\u96FE\u5F25\u6F2B\u3001\u6F6E\u6E7F\u9634\u51B7",
        \u5730\u7406: "\u897F\u5317\u504F\u5317\u3001\u6C34\u8FB9\u6697\u5904\u3001\u732A\u5708\u3001\u5395\u6240\u3001\u9152\u7A96\u3001\u5730\u4E0B\u3001\u6F6E\u6E7F\u4E4B\u5730\u3001\u540E\u95E8",
        \u4EBA\u7269: "\u9152\u9B3C\u3001\u9690\u58EB\u3001\u6000\u5B55\u4E4B\u4EBA\u3001\u6697\u4E2D\u884C\u4E8B\u8005\u3001\u4EAB\u4E50\u4E4B\u4EBA\u3001\u798F\u62A5\u79EF\u5FB7\u8005\u3001\u61D2\u60F0\u8005",
        \u6027\u60C5: "\u6697\u4E2D\u884C\u4E8B\u3001\u4EAB\u4E50\u5B89\u9038\u3001\u591A\u798F\u591A\u5BFF\u3001\u5584\u4E8E\u9690\u5FCD\u3001\u6E34\u671B\u5149\u660E\u3001\u4F18\u67D4\u5BE1\u65AD\u3001\u80C6\u5C0F\u591A\u8651",
        \u5F62\u6001: "\u9762\u9ED1\u4F53\u80D6\u3001\u6B65\u6001\u8E52\u8DDA\u3001\u591A\u8089\u591A\u798F\u76F8",
        \u4EBA\u4F53: "\u80BE\u810F\u3001\u5934\u90E8\u3001\u8180\u80F1\u3001\u8840\u6DB2\u3001\u6392\u6CC4\u7CFB\u7EDF",
        \u9759\u7269: "\u9152\u7C7B\u3001\u6DB2\u4F53\u3001\u6C34\u4EA7\u54C1\u3001\u836F\u7269\u3001\u6BD2\u54C1\u3001\u96E8\u5177\u3001\u5730\u4E0B\u6C34",
        \u52A8\u7269: "\u732A\u3001\u9C7C\u7C7B\u3001\u6C34\u751F\u7269",
        \u8272\u5F69: "\u9ED1\u8272\u3001\u6DF1\u84DD\u8272\u3001\u7070\u8272",
        \u6570\u5B57: "\u4E00\u3001\u516D",
        \u5176\u5B83: "\u767B\u660E\u4E3B\u6697\u4E2D\u9634\u96E8\uFF0C\u51E1\u4E34\u4E4B\u4E3B\u6709\u6697\u4E2D\u884C\u4E8B\u3001\u9634\u96E8\u4E0D\u660E\u4E4B\u4E8B\u3002\u6D4B\u6697\u4E8B\u770B\u767B\u660E\u3002\u4EA5\u4E3A\u5929\u95E8\u4E4B\u5C3D\uFF0C\u53C8\u4E3A\u5B55\u80B2\u4E4B\u8C61\u2014\u2014\u4E8B\u7269\u5728\u6697\u4E2D\u5B55\u80B2\u51C6\u5907\u65B0\u751F"
      }
    }
  };

  // src/data/yun_chou.json
  var yun_chou_default = {
    \u4E09\u8BC8: [
      {
        \u540D\u79F0: "\u771F\u8BC8",
        \u6761\u4EF6: {
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E59", "\u4E19", "\u4E01"],
          \u516B\u795E: ["\u592A\u9634"]
        },
        \u63CF\u8FF0: "\u4E09\u5409\u95E8\u5408\u4E09\u5947\u4E34\u592A\u9634\u4E4B\u4F4D\u3002\u592A\u9634\u4E3B\u6697\u4E2D\u8C0B\u5212\u3001\u9690\u79D8\u884C\u4E8B\u3002\u6B64\u683C\u4E3A\u4E0A\u5409\uFF0C\u53EF\u7528\u4E8E\u6DF1\u5EA6\u5BC6\u8C0B\u3001\u79D8\u5BC6\u8C08\u5224\u3001\u6697\u4E2D\u5E03\u5C40\u3002\u5229\u65BD\u6069\u3001\u9690\u9041\u3001\u7948\u7977\u3001\u6C42\u4ED9\u3001\u9690\u5C45\u3001\u5408\u836F\u3001\u6CBB\u75C5\u3002\u5982\u540C\u5175\u6CD5'\u6697\u5EA6\u9648\u4ED3'\uFF0C\u8868\u9762\u5E73\u9759\u5B9E\u5219\u6697\u4E2D\u8FD0\u4F5C\u3002"
      },
      {
        \u540D\u79F0: "\u91CD\u8BC8",
        \u6761\u4EF6: {
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E59", "\u4E19", "\u4E01"],
          \u516B\u795E: ["\u4E5D\u5730"]
        },
        \u63CF\u8FF0: "\u4E09\u5409\u95E8\u5408\u4E09\u5947\u4E34\u4E5D\u5730\u4E4B\u4F4D\u3002\u4E5D\u5730\u4E3B\u539A\u91CD\u7A33\u56FA\u3001\u6DF1\u6F5C\u86F0\u4F0F\u3002\u6B64\u683C\u4E3A\u4E0A\u5409\uFF0C\u53EF\u7528\u4E8E\u957F\u671F\u6218\u7565\u5E03\u5C40\u3001\u8D22\u5BCC\u79EF\u7D2F\u3001\u7A33\u56FA\u9635\u5730\u3002\u5229\u8FDB\u4EBA\u53E3\u3001\u6C42\u8D22\u3001\u62DC\u5B98\u3001\u6295\u7235\u3001\u8BBE\u4F0F\u3001\u57CB\u4F0F\u3001\u51FA\u5E08\u3002\u5982\u540C\u5175\u6CD5'\u4EE5\u9038\u5F85\u52B3'\uFF0C\u4EE5\u4E0D\u53D8\u5E94\u4E07\u53D8\u3002"
      },
      {
        \u540D\u79F0: "\u4F11\u8BC8",
        \u6761\u4EF6: {
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E59", "\u4E19", "\u4E01"],
          \u516B\u795E: ["\u516D\u5408"]
        },
        \u63CF\u8FF0: "\u4E09\u5409\u95E8\u5408\u4E09\u5947\u4E34\u516D\u5408\u4E4B\u4F4D\u3002\u516D\u5408\u4E3B\u548C\u8C10\u3001\u5408\u4F5C\u3001\u4EBA\u9645\u5173\u7CFB\u3002\u6B64\u683C\u4E3A\u4E0A\u5409\uFF0C\u53EF\u7528\u4E8E\u516C\u5173\u8C08\u5224\u3001\u56E2\u961F\u534F\u4F5C\u3001\u5316\u89E3\u77DB\u76FE\u3002\u5229\u5408\u836F\u3001\u6CBB\u75AB\u3001\u795B\u90AA\u3001\u7948\u7977\u3001\u5AC1\u5A36\u3001\u8FDC\u884C\u3002\u5982\u540C\u5175\u6CD5'\u4E0D\u6218\u800C\u5C48\u4EBA\u4E4B\u5175'\uFF0C\u4EE5\u548C\u4E3A\u8D35\u501F\u529B\u6253\u529B\u3002"
      }
    ],
    \u4E94\u5047: [
      {
        \u540D\u79F0: "\u5929\u5047",
        \u6761\u4EF6: {
          \u95E8: ["\u666F\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E59", "\u4E19", "\u4E01"],
          \u516B\u795E: ["\u4E5D\u5929"]
        },
        \u63CF\u8FF0: "\u666F\u95E8\u5408\u4E09\u5947\u4E34\u4E5D\u5929\u4E4B\u4F4D\u3002\u4E5D\u5929\u4E3B\u9AD8\u8FDC\u5F20\u626C\u3001\u5927\u5F00\u5927\u5408\u3002\u6B64\u683C\u4E3A\u4E0A\u5409\uFF0C\u53EF\u501F\u5929\u4E4B\u52BF\u5927\u5F20\u65D7\u9F13\u3002\u5229\u4E89\u6218\u3001\u8BC9\u8BBC\u3001\u89C1\u8D35\u3001\u6C42\u5B98\u3001\u4E0A\u4E66\u3001\u732E\u7B56\u3001\u626C\u5175\u3002\u5982\u540C'\u631F\u5929\u5B50\u4EE5\u4EE4\u8BF8\u4FAF'\uFF0C\u501F\u6743\u5A01\u4E4B\u529B\u884C\u4E8B\u3002"
      },
      {
        \u540D\u79F0: "\u5730\u5047",
        \u6761\u4EF6: {
          \u95E8: ["\u675C\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E01", "\u5DF1", "\u7678"],
          \u516B\u795E: ["\u4E5D\u5730", "\u592A\u9634", "\u516D\u5408"]
        },
        \u63CF\u8FF0: "\u675C\u95E8\u5408\u4E01\u5DF1\u7678\u4E34\u4E5D\u5730/\u592A\u9634/\u516D\u5408\u4E4B\u4F4D\u3002\u675C\u95E8\u4E3B\u9690\u85CF\u5C01\u9501\uFF0C\u9634\u795E\u4E3B\u6C89\u6F5C\u4F0F\u85CF\u3002\u6B64\u683C\u4E3A\u4E0A\u5409\uFF0C\u53D6\u8C61\u6781\u9634\u3002\u5229\u6F5C\u85CF\u3001\u57CB\u4F0F\u3001\u9003\u4EA1\u3001\u8EB2\u707E\u3001\u63A2\u79C1\u4E8B\u3001\u884C\u95F4\u8C0D\u3002\u5982\u540C'\u91D1\u8749\u8131\u58F3'\u4E4B\u8BA1\u3002"
      },
      {
        \u540D\u79F0: "\u4EBA\u5047",
        \u6761\u4EF6: {
          \u95E8: ["\u60CA\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E01", "\u5DF1", "\u7678"],
          \u516B\u795E: ["\u516D\u5408"]
        },
        \u63CF\u8FF0: "\u60CA\u95E8\u5408\u4E01\u5DF1\u7678\u4E34\u516D\u5408\u4E4B\u4F4D\u3002\u60CA\u95E8\u4E3B\u60CA\u5413\u53E3\u820C\uFF0C\u516D\u5408\u4E3B\u548C\u5408\u8054\u7EDC\u3002\u6B64\u683C\u4E3A\u4E2D\u5409\uFF0C\u53EF\u6563\u5E03\u8C23\u8A00\u3001\u771F\u5047\u96BE\u8FA8\u3002\u5229\u6355\u6349\u9003\u4EA1\u3001\u8FFD\u503A\u3001\u8C08\u5224\u4E2D\u5FC3\u7406\u6218\u3001\u6563\u5E03\u865A\u5047\u60C5\u62A5\u4EE4\u5BF9\u624B\u5185\u8BA7\u6216\u6050\u614C\u3002"
      },
      {
        \u540D\u79F0: "\u795E\u5047",
        \u6761\u4EF6: {
          \u95E8: ["\u4F24\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E01", "\u5DF1", "\u7678"],
          \u516B\u795E: ["\u4E5D\u5929"]
        },
        \u63CF\u8FF0: "\u4F24\u95E8\u5408\u4E01\u5DF1\u7678\u4E34\u4E5D\u5929\u4E4B\u4F4D\u3002\u4F24\u95E8\u4E3B\u635F\u4F24\u53D8\u9769\uFF0C\u4E5D\u5929\u4E3B\u5F20\u626C\u52BF\u529B\u3002\u6B64\u683C\u4E3A\u4E2D\u5409\uFF0C\u53EF\u501F\u795E\u4E4B\u529B\u5904\u7406\u6DF1\u5C42\u9690\u60A3\u3002\u5229\u796D\u7940\u3001\u501F\u7528'\u5929\u610F'\u6216'\u4E0D\u53EF\u6297\u529B'\u63A9\u76D6\u4EBA\u4E3A\u64CD\u4F5C\u3001\u5236\u9020\u5047\u8C61\u8FF7\u60D1\u5FC3\u667A\u3002"
      },
      {
        \u540D\u79F0: "\u9B3C\u5047",
        \u6761\u4EF6: {
          \u95E8: ["\u6B7B\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E01", "\u5DF1", "\u7678"],
          \u516B\u795E: ["\u4E5D\u5730"]
        },
        \u63CF\u8FF0: "\u6B7B\u95E8\u5408\u4E01\u5DF1\u7678\u4E34\u4E5D\u5730\u4E4B\u4F4D\u3002\u6B7B\u95E8\u4E3B\u6B7B\u4EA1\u7EC8\u7ED3\uFF0C\u4E5D\u5730\u4E3B\u571F\u5730\u6C89\u6F5C\u3002\u6B64\u683C\u4E3A\u4E2D\u5409\uFF0C\u53EF\u501F\u9B3C\u4E4B\u529B\u7406\u56FA\u5B9A\u8D44\u4EA7\u3002\u5229\u8D85\u5EA6\u4EA1\u7075\u3001\u7834\u571F\u4FEE\u8314\u3001\u4F10\u90AA\u3001\u72E9\u730E\u3001\u5B89\u6C11\u3002\u7F6E\u4E4B\u6B7B\u5730\u800C\u540E\u751F\u3002"
      }
    ],
    \u4E5D\u9041: [
      {
        \u540D\u79F0: "\u5929\u9041",
        \u6761\u4EF6: {
          \u95E8: ["\u751F\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E19"],
          \u5730\u76D8\u5E72: ["\u4E01"]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E19\u5947+\u751F\u95E8+\u5730\u76D8\u4E01\u5947\u3002\u53CC\u706B\u5947\u4F1A\u4E8E\u751F\u95E8\uFF0C\u65E5\u6708\u4E4B\u7CBE\u540C\u8F89\u3001\u9633\u6C14\u6781\u76DB\u3002\u6B64\u683C\u4E3A\u5927\u5409\uFF0C\u6700\u5229\u4E8E\u5347\u8FC1\u3001\u6C42\u8D22\u3001\u51FA\u5F81\u3001\u9762\u89C1\u8D35\u4EBA\uFF0C\u6240\u5411\u62AB\u9761\u3002"
      },
      {
        \u540D\u79F0: "\u5730\u9041",
        \u6761\u4EF6: {
          \u95E8: ["\u5F00\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E59"],
          \u5730\u76D8\u5E72: ["\u5DF1"]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E59\u5947+\u5F00\u95E8+\u5730\u76D8\u516D\u5DF1\u3002\u4E59\u5DF1\u5408\u4E8E\u5F00\u95E8\uFF0C\u65E5\u7CBE\u5165\u660E\u5802\u3002\u6B64\u683C\u4E3A\u5927\u5409\uFF0C\u6700\u5229\u4E8E\u5EFA\u9020\u3001\u5B89\u8425\u624E\u5BE8\u3001\u57CB\u4F0F\u3001\u9632\u5B88\u3002\u5728\u6B64\u65B9\u9690\u853D\uFF0C\u654C\u4EBA\u65E0\u6CD5\u5BDF\u89C9\u3002\u4EA6\u5229\u9003\u4EA1\u3001\u8BBE\u4F0F\u3002"
      },
      {
        \u540D\u79F0: "\u4EBA\u9041",
        \u6761\u4EF6: {
          \u95E8: ["\u4F11\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E01"],
          \u516B\u795E: ["\u592A\u9634"]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E01\u5947+\u4F11\u95E8+\u592A\u9634\u3002\u661F\u5947\u5408\u4F11\u95E8\u4E34\u592A\u9634\u4E4B\u4F4D\uFF0C\u6781\u5EA6\u548C\u8C10\u3002\u6B64\u683C\u4E3A\u5927\u5409\uFF0C\u6700\u5229\u4E8E\u548C\u8C08\u3001\u76F8\u4EB2\u3001\u7ED3\u4EA4\u8D35\u4EBA\u3001\u5BC6\u8C0B\u6C42\u8D24\u3002\u8D35\u4EBA\u6697\u4E2D\u9F0E\u529B\u76F8\u52A9\uFF0C\u4EBA\u9645\u7545\u8FBE\u3002"
      },
      {
        \u540D\u79F0: "\u98CE\u9041",
        \u6761\u4EF6: {
          \u5929\u76D8\u5E72: ["\u4E59"],
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5BAB\u4F4D: [4]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E59\u5947+\u5409\u95E8(\u5F00/\u4F11/\u751F)+\u5DFD\u56DB\u5BAB(\u98CE\u4F4D)\u3002\u4E59\u6728\u5F97\u98CE\u4F4D\u4E4B\u52A9\u5982\u864E\u6DFB\u7FFC\u3002\u6B64\u683C\u4E3A\u4E2D\u5409\uFF0C\u5229\u4E8E\u987A\u6C34\u63A8\u821F\u3001\u501F\u98CE\u706B\u4E4B\u52BF\u653B\u51FB\u3001\u501F\u52A9\u8206\u8BBA\u548C\u4F20\u64AD\u529B\u91CF\u8FC5\u901F\u884C\u52A8\u3002\u5982\u540C'\u75BE\u98CE\u77E5\u52B2\u8349'\uFF0C\u5FEB\u901F\u51B3\u65AD\u53EF\u6210\u5176\u4E8B\u3002"
      },
      {
        \u540D\u79F0: "\u4E91\u9041",
        \u6761\u4EF6: {
          \u5929\u76D8\u5E72: ["\u4E59"],
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5730\u76D8\u5E72: ["\u8F9B"]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E59\u5947+\u5409\u95E8(\u5F00/\u4F11/\u751F)+\u5730\u76D8\u516D\u8F9B\u3002\u4E91\u96FE\u853D\u65E5\uFF0C\u5229\u4E8E\u9690\u85CF\u884C\u8E2A\u3001\u6697\u4E2D\u6C42\u53D8\u3001\u8BA9\u5BF9\u624B\u770B\u4E0D\u6E05\u771F\u5B9E\u610F\u56FE\u3002\u5982\u540C'\u4E91\u9F99\u98CE\u864E'\uFF0C\u987A\u5E94\u5929\u65F6\u53EF\u8FBE\u76EE\u7684\u3002"
      },
      {
        \u540D\u79F0: "\u9F99\u9041",
        \u6761\u4EF6: {
          \u5929\u76D8\u5E72: ["\u4E59"],
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5BAB\u4F4D: [1]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E59\u5947+\u5409\u95E8(\u5F00/\u4F11/\u751F)+\u574E\u4E00\u5BAB(\u6C34\u4F4D)\u3002\u9752\u9F99\u5165\u6D77\uFF0C\u5145\u6EE1\u53D8\u9769\u4E0E\u98A0\u8986\u6027\u7684\u529B\u91CF\u3002\u6B64\u683C\u4E3A\u4E0A\u5409\uFF0C\u6700\u5229\u4E8E\u6C34\u4E0A\u4F5C\u4E1A\u3001\u822A\u6D77\u3001\u7948\u96E8\u3001\u7A81\u7834\u56F0\u5883\u3001\u521B\u65B0\u53D8\u9769\u3002\u4EA6\u53EF\u914D\u5408\u5730\u76D8\u516D\u7678\u589E\u5F3A\u3002"
      },
      {
        \u540D\u79F0: "\u864E\u9041",
        \u6761\u4EF6: {
          \u5929\u76D8\u5E72: ["\u4E59"],
          \u95E8: ["\u5F00\u95E8", "\u4F11\u95E8", "\u751F\u95E8"],
          \u5730\u76D8\u5E72: ["\u8F9B"],
          \u5BAB\u4F4D: [8]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E59\u5947+\u5409\u95E8(\u5F00/\u4F11/\u751F)+\u5730\u76D8\u516D\u8F9B+\u826E\u516B\u5BAB(\u5C71\u4F4D)\u3002\u653E\u864E\u5F52\u5C71\uFF0C\u4E3B\u5A01\u731B\u5F3A\u608D\u3002\u6B64\u683C\u4E3A\u4E2D\u5409\uFF0C\u6700\u5229\u4E8E\u5C71\u5730\u4F5C\u6218\u3001\u9632\u5B88\u3001\u62B5\u5FA1\u3001\u62DB\u5175\u4E70\u9A6C\u3001\u5EFA\u7ACB\u6839\u636E\u5730\u3001\u4FEE\u7B51\u9632\u5FA1\u5DE5\u4E8B\u3002"
      },
      {
        \u540D\u79F0: "\u795E\u9041",
        \u6761\u4EF6: {
          \u95E8: ["\u751F\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E19"],
          \u516B\u795E: ["\u4E5D\u5929"]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E19\u5947+\u751F\u95E8+\u4E5D\u5929\u3002\u4E19\u4E3A\u592A\u9633\u5149\u660E\u3001\u751F\u95E8\u4E3A\u4E07\u7269\u751F\u53D1\u3001\u4E5D\u5929\u4E3A\u5F00\u5F20\u52BF\u529B\u3002\u6B64\u683C\u4E3A\u5927\u5409\uFF0C\u795E\u660E\u5E87\u4F51\u3002\u6700\u5229\u4E8E\u4E3B\u52A8\u51FA\u51FB\u3001\u796D\u7940\u795E\u7075\u3001\u53D1\u52A8\u7A81\u7136\u7684\u731B\u70C8\u653B\u52BF\uFF0C\u52BF\u5982\u7834\u7AF9\u3002"
      },
      {
        \u540D\u79F0: "\u9B3C\u9041",
        \u6761\u4EF6: {
          \u95E8: ["\u675C\u95E8"],
          \u5929\u76D8\u5E72: ["\u4E01"],
          \u516B\u795E: ["\u4E5D\u5730"]
        },
        \u63CF\u8FF0: "\u5929\u76D8\u4E01\u5947+\u675C\u95E8+\u4E5D\u5730\u3002\u4E01\u4E3A\u6697\u706B\u3001\u675C\u95E8\u4E3A\u5C01\u95ED\u9690\u533F\u3001\u4E5D\u5730\u4E3A\u6F5C\u4F0F\u4E4B\u5730\u3002\u6B64\u683C\u4E3A\u4E2D\u5409\uFF0C\u6700\u5229\u4E8E\u6697\u4E2D\u884C\u4E8B\u3001\u60C5\u62A5\u6536\u96C6\u3001\u9690\u533F\u673A\u5BC6\u3001\u8EB2\u907F\u707E\u7978\u3002\u4EA6\u5229\u8D85\u5EA6\u4EA1\u7075\u3001\u8FDB\u884C\u6781\u5176\u9690\u79D8\u7684\u7834\u574F\u6D3B\u52A8\uFF0C\u5982\u540C\u9B3C\u9B45\u3002"
      }
    ]
  };

  // src/interpretation.ts
  function getShiGanKeYing(skyStem, earthStem) {
    const key = `${skyStem}\u52A0${earthStem}`;
    const data = shi_gan_ke_ying_default[key];
    if (!data) return null;
    return { key, name: data.name, type: data.type, desc: data.desc };
  }
  function getPalaceKeYing(skyStem, earthStem, hiddenStems = [], jiGanStem) {
    const results = [];
    const tianStem = earthStem;
    const diStem = skyStem;
    const main = getShiGanKeYing(tianStem, diStem);
    if (main) results.push({ ...main, source: "\u5929\u76D8" });
    if (jiGanStem) {
      const ji = getShiGanKeYing(jiGanStem, diStem);
      if (ji) results.push({ ...ji, source: "\u5BC4\u5BAB" });
    }
    for (const hs of hiddenStems) {
      const r = getShiGanKeYing(hs, diStem);
      if (r) results.push({ ...r, source: "\u6697\u5E72" });
    }
    return results;
  }
  var TWELVE_STAGES = ["\u957F\u751F", "\u6C90\u6D74", "\u51A0\u5E26", "\u4E34\u5B98", "\u5E1D\u65FA", "\u8870", "\u75C5", "\u6B7B", "\u5893", "\u7EDD", "\u80CE", "\u517B"];
  var BRANCHES2 = ["\u5B50", "\u4E11", "\u5BC5", "\u536F", "\u8FB0", "\u5DF3", "\u5348", "\u672A", "\u7533", "\u9149", "\u620C", "\u4EA5"];
  var PALACE_BRANCHES = {
    1: ["\u5B50"],
    // 坎
    2: ["\u672A", "\u7533"],
    // 坤
    3: ["\u536F"],
    // 震
    4: ["\u8FB0", "\u5DF3"],
    // 巽
    // 5: 中宫无地支
    6: ["\u620C", "\u4EA5"],
    // 乾
    7: ["\u9149"],
    // 兑
    8: ["\u4E11", "\u5BC5"],
    // 艮
    9: ["\u5348"]
    // 离
  };
  var CHANGSHENG_START = {
    "\u7532": { idx: 11, yang: true },
    // 长生在亥
    "\u4E19": { idx: 2, yang: true },
    // 长生在寅
    "\u620A": { idx: 2, yang: true },
    // 长生在寅 (同丙)
    "\u5E9A": { idx: 5, yang: true },
    // 长生在巳
    "\u58EC": { idx: 8, yang: true },
    // 长生在申
    "\u4E59": { idx: 6, yang: false },
    // 长生在午
    "\u4E01": { idx: 9, yang: false },
    // 长生在酉
    "\u5DF1": { idx: 9, yang: false },
    // 长生在酉 (同丁)
    "\u8F9B": { idx: 0, yang: false },
    // 长生在子
    "\u7678": { idx: 3, yang: false }
    // 长生在卯
  };
  function getChangSheng(stem, branch) {
    const cfg = CHANGSHENG_START[stem];
    if (!cfg) return null;
    const bi = BRANCHES2.indexOf(branch);
    if (bi < 0) return null;
    const offset = cfg.yang ? (bi - cfg.idx + 12) % 12 : (cfg.idx - bi + 12) % 12;
    return TWELVE_STAGES[offset];
  }
  function getPalaceChangSheng(palaceNumber, skyStem, earthStem, hiddenStems = [], jiGanStem) {
    const branches = PALACE_BRANCHES[palaceNumber];
    if (!branches || branches.length === 0) return [];
    function lookup(stem) {
      return branches.map((b) => ({ branch: b, stage: getChangSheng(stem, b) || "" })).filter((r) => r.stage);
    }
    const results = [];
    if (earthStem) results.push({ label: `\u5929${earthStem}`, stem: earthStem, stages: lookup(earthStem) });
    if (jiGanStem) results.push({ label: `\u5BC4${jiGanStem}`, stem: jiGanStem, stages: lookup(jiGanStem) });
    if (skyStem) results.push({ label: `\u5730${skyStem}`, stem: skyStem, stages: lookup(skyStem) });
    for (const hs of hiddenStems) {
      results.push({ label: `\u6697${hs}`, stem: hs, stages: lookup(hs) });
    }
    return results.filter((r) => r.stages.length > 0);
  }
  var geJuData = ge_ju_duan_yu_default;
  function getGeJuByName(name) {
    const ji = geJuData.\u5409\u683C.find((g) => g.name === name);
    if (ji) return { ...ji, isAuspicious: true };
    const xiong = geJuData.\u51F6\u683C.find((g) => g.name === name);
    if (xiong) return { ...xiong, isAuspicious: false };
    return null;
  }
  function getAllJiGe() {
    return geJuData.\u5409\u683C.map((g) => ({ ...g, isAuspicious: true }));
  }
  function getAllXiongGe() {
    return geJuData.\u51F6\u683C.map((g) => ({ ...g, isAuspicious: false }));
  }
  var yongShenData = yong_shen_default;
  function getYongShen(stem) {
    return yongShenData[stem] || null;
  }
  var zhiFuData = zhi_fu_ke_ying_default;
  function getZhiFuKeYing(star, branch) {
    const starData = zhiFuData[star];
    if (!starData) return null;
    return starData[branch] || null;
  }
  function getStarDetail(star) {
    return jiu_xing_default[star] || null;
  }
  function getDoorDetail(door) {
    return ba_men_default[door] || null;
  }
  function getGodDetail(god) {
    return ba_shen_default[god] || null;
  }
  function getPalaceDetail(palaceNumber) {
    return gong_wei_default[String(palaceNumber)] || null;
  }
  function getShenJiangDetail(branch) {
    return shi_er_shen_jiang_default[branch] || null;
  }
  function getYunChouPatterns(door, skyStem, earthStem, god, palaceNumber) {
    const results = [];
    const data = yun_chou_default;
    for (const category of ["\u4E09\u8BC8", "\u4E94\u5047", "\u4E5D\u9041"]) {
      const patterns = data[category] || [];
      for (const p of patterns) {
        const cond = p.\u6761\u4EF6;
        let matched = true;
        if (cond.\u95E8) {
          if (!cond.\u95E8.includes(door)) {
            matched = false;
          }
        }
        if (cond.\u5929\u76D8\u5E72 && matched) {
          if (!cond.\u5929\u76D8\u5E72.includes(skyStem)) {
            matched = false;
          }
        }
        if (cond.\u5730\u76D8\u5E72 && matched) {
          if (!cond.\u5730\u76D8\u5E72.includes(earthStem)) {
            matched = false;
          }
        }
        if (cond.\u516B\u795E && matched) {
          if (!cond.\u516B\u795E.includes(god)) {
            matched = false;
          }
        }
        if (cond.\u5BAB\u4F4D && matched) {
          if (!cond.\u5BAB\u4F4D.includes(palaceNumber)) {
            matched = false;
          }
        }
        if (matched) {
          results.push({
            \u7C7B\u522B: category,
            \u540D\u79F0: p.\u540D\u79F0,
            \u63CF\u8FF0: p.\u63CF\u8FF0
          });
        }
      }
    }
    return results;
  }
  function palaceElement(p) {
    const m = { 1: "\u6C34", 2: "\u571F", 3: "\u6728", 4: "\u6728", 6: "\u91D1", 7: "\u91D1", 8: "\u571F", 9: "\u706B" };
    return m[p] || "";
  }
  function doorElement(door) {
    const m = {
      "\u4F11\u95E8": "\u6C34",
      "\u751F\u95E8": "\u571F",
      "\u4F24\u95E8": "\u6728",
      "\u675C\u95E8": "\u6728",
      "\u666F\u95E8": "\u706B",
      "\u6B7B\u95E8": "\u571F",
      "\u60CA\u95E8": "\u91D1",
      "\u5F00\u95E8": "\u91D1"
    };
    return m[door] || "";
  }
  function starElement(star) {
    const m = {
      "\u5929\u84EC": "\u6C34",
      "\u5929\u82AE": "\u571F",
      "\u5929\u51B2": "\u6728",
      "\u5929\u8F85": "\u6728",
      "\u5929\u79BD": "\u571F",
      "\u5929\u5FC3": "\u91D1",
      "\u5929\u67F1": "\u91D1",
      "\u5929\u4EFB": "\u571F",
      "\u5929\u82F1": "\u706B"
    };
    return m[star] || "";
  }
  function wxGenerates(a, b) {
    const g = { "\u6728": "\u706B", "\u706B": "\u571F", "\u571F": "\u91D1", "\u91D1": "\u6C34", "\u6C34": "\u6728" };
    return g[a] === b;
  }
  function wxRestricts2(a, b) {
    const r = { "\u6728": "\u571F", "\u571F": "\u6C34", "\u6C34": "\u706B", "\u706B": "\u91D1", "\u91D1": "\u6728" };
    return r[a] === b;
  }
  function gravePalace(elem) {
    const m = { "\u706B": [6], "\u6C34": [4], "\u91D1": [8], "\u6728": [2], "\u571F": [4] };
    return m[elem] || [];
  }
  function detectSpecialPatterns(palaceNumber, skyStem, earthStem, door, star, god, zhiShiDoor, dayGan, yearGan, monthGan) {
    const results = [];
    if (skyStem === "\u4E59" && palaceNumber === 3 || skyStem === "\u4E19" && (palaceNumber === 9 || palaceNumber === 3) || skyStem === "\u4E01" && palaceNumber === 7) {
      results.push("\u4E09\u5947\u5347\u6BBF");
    }
    if (skyStem === "\u4E59" && (palaceNumber === 3 || palaceNumber === 4) || skyStem === "\u4E19" && (palaceNumber === 4 || palaceNumber === 9) || skyStem === "\u4E01" && palaceNumber === 9) {
      results.push("\u5947\u6E38\u7984\u4F4D");
    }
    if (zhiShiDoor && door === zhiShiDoor && (skyStem === "\u4E59" || skyStem === "\u4E19" || skyStem === "\u4E01")) {
      results.push("\u4E09\u5947\u5F97\u4F7F");
    }
    if (zhiShiDoor && door === zhiShiDoor && earthStem === "\u4E01") {
      results.push("\u7389\u5973\u5B88\u95E8");
    }
    const hePairs = [["\u4E59", "\u5E9A"], ["\u4E19", "\u8F9B"], ["\u4E01", "\u58EC"], ["\u620A", "\u7678"]];
    for (const [a, b] of hePairs) {
      if (skyStem === a && earthStem === b || skyStem === b && earthStem === a) {
        results.push("\u5947\u4EEA\u76F8\u5408");
        break;
      }
    }
    const dElem = doorElement(door);
    const pElem = palaceElement(palaceNumber);
    if (dElem && pElem && dElem !== pElem) {
      if (wxGenerates(dElem, pElem)) results.push("\u95E8\u751F\u5BAB");
      if (wxGenerates(pElem, dElem)) results.push("\u5BAB\u751F\u95E8");
      if (wxRestricts2(dElem, pElem)) results.push("\u95E8\u8FEB\u5BAB");
      if (wxRestricts2(pElem, dElem)) results.push("\u5BAB\u8FEB\u95E8");
    }
    if (skyStem === "\u4E59" && palaceNumber === 2) results.push("\u4E59\u5947\u5165\u5893");
    if (skyStem === "\u4E19" && palaceNumber === 6) results.push("\u4E19\u5947\u5165\u5893");
    if (skyStem === "\u4E01" && palaceNumber === 8) results.push("\u4E01\u5947\u5165\u5893");
    if (skyStem === "\u4E59" && earthStem === "\u5E9A" || skyStem === "\u4E19" && earthStem === "\u58EC" || skyStem === "\u4E01" && earthStem === "\u7678") {
      results.push("\u4E09\u5947\u53D7\u5236");
    }
    if (skyStem === "\u620A" && palaceNumber === 3 || skyStem === "\u5DF1" && palaceNumber === 2 || skyStem === "\u5E9A" && palaceNumber === 8 || skyStem === "\u8F9B" && palaceNumber === 9 || skyStem === "\u58EC" && palaceNumber === 4 || skyStem === "\u7678" && palaceNumber === 4) {
      results.push("\u516D\u4EEA\u51FB\u5211");
    }
    const sElem = starElement(star);
    if (sElem && gravePalace(sElem).includes(palaceNumber)) results.push("\u661F\u5165\u5893");
    if (dElem && gravePalace(dElem).includes(palaceNumber)) results.push("\u95E8\u5165\u5893");
    if (dayGan) {
      if (skyStem === "\u5E9A" && earthStem === dayGan) results.push("\u98DE\u5E72\u683C");
      if (earthStem === "\u5E9A" && skyStem === dayGan) results.push("\u4F0F\u5E72\u683C");
    }
    if (yearGan && skyStem === "\u5E9A" && earthStem === yearGan) results.push("\u5C81\u683C");
    if (monthGan && skyStem === "\u5E9A" && earthStem === monthGan) results.push("\u6708\u683C");
    if (skyStem === "\u5E9A" && earthStem === "\u4E59") results.push("\u5947\u683C");
    if (skyStem === "\u4E19" && earthStem === "\u8F9B") {
      results.push("\u6096\u683C");
    }
    return results;
  }

  // src/engines/shijia.ts
  var SANQI_LIUYI = ["\u620A", "\u5DF1", "\u5E9A", "\u8F9B", "\u58EC", "\u7678", "\u4E01", "\u4E19", "\u4E59"];
  var LIUJIA_XUN = {
    "\u7532\u5B50": "\u620A",
    "\u7532\u620C": "\u5DF1",
    "\u7532\u7533": "\u5E9A",
    "\u7532\u5348": "\u8F9B",
    "\u7532\u8FB0": "\u58EC",
    "\u7532\u5BC5": "\u7678"
  };
  var PALACE_CLOCKWISE = [2, 7, 6, 1, 8, 3, 4, 9];
  var PALACE_COUNTER_CLOCKWISE = [2, 9, 4, 3, 8, 1, 6, 7];
  var STAR_SEQUENCE = ["\u5929\u5FC3", "\u5929\u84EC", "\u5929\u4EFB", "\u5929\u51B2", "\u5929\u8F85", "\u5929\u82F1", "\u5929\u82AE", "\u5929\u67F1"];
  var GATE_SEQUENCE = ["\u4F11\u95E8", "\u751F\u95E8", "\u4F24\u95E8", "\u675C\u95E8", "\u666F\u95E8", "\u6B7B\u95E8", "\u60CA\u95E8", "\u5F00\u95E8"];
  var STAR_ORIGINAL_POSITIONS = {
    "\u5929\u84EC": 1,
    "\u5929\u82AE": 2,
    "\u5929\u51B2": 3,
    "\u5929\u8F85": 4,
    "\u5929\u79BD": 5,
    "\u5929\u5FC3": 6,
    "\u5929\u67F1": 7,
    "\u5929\u4EFB": 8,
    "\u5929\u82F1": 9
  };
  var GATE_ORIGINAL_POSITIONS = {
    "\u4F11\u95E8": 1,
    "\u751F\u95E8": 8,
    "\u4F24\u95E8": 3,
    "\u675C\u95E8": 4,
    "\u666F\u95E8": 9,
    "\u6B7B\u95E8": 2,
    "\u60CA\u95E8": 7,
    "\u5F00\u95E8": 6
  };
  var DEITIES = ["\u503C\u7B26", "\u817E\u86C7", "\u592A\u9634", "\u516D\u5408", "\u767D\u864E", "\u7384\u6B66", "\u4E5D\u5730", "\u4E5D\u5929"];
  var STEM_COLORS = {
    "\u7532": "#228B22",
    "\u4E59": "#228B22",
    "\u4E19": "#DC143C",
    "\u4E01": "#DC143C",
    "\u620A": "#DAA520",
    "\u5DF1": "#DAA520",
    "\u5E9A": "#B8860B",
    "\u8F9B": "#B8860B",
    "\u58EC": "#4169E1",
    "\u7678": "#4169E1"
  };
  var YI_MA_MAP = {
    "\u7533": "\u5BC5",
    "\u5B50": "\u5BC5",
    "\u8FB0": "\u5BC5",
    "\u5DF3": "\u4EA5",
    "\u9149": "\u4EA5",
    "\u4E11": "\u4EA5",
    "\u5BC5": "\u7533",
    "\u5348": "\u7533",
    "\u620C": "\u7533",
    "\u4EA5": "\u5DF3",
    "\u536F": "\u5DF3",
    "\u672A": "\u5DF3"
  };
  var PALACE_BRANCHES2 = {
    1: ["\u5B50"],
    2: ["\u672A", "\u7533"],
    3: ["\u536F"],
    4: ["\u8FB0", "\u5DF3"],
    5: [],
    6: ["\u620C", "\u4EA5"],
    7: ["\u9149"],
    8: ["\u4E11", "\u5BC5"],
    9: ["\u5348"]
  };
  var BRANCH_TO_PALACE2 = {
    "\u5B50": 1,
    "\u4E11": 8,
    "\u5BC5": 8,
    "\u536F": 3,
    "\u8FB0": 4,
    "\u5DF3": 4,
    "\u5348": 9,
    "\u672A": 2,
    "\u7533": 2,
    "\u9149": 7,
    "\u620C": 6,
    "\u4EA5": 6
  };
  var PALACE_NAMES2 = {
    1: "\u574E",
    2: "\u5764",
    3: "\u9707",
    4: "\u5DFD",
    5: "\u4E2D",
    6: "\u4E7E",
    7: "\u5151",
    8: "\u826E",
    9: "\u79BB"
  };
  var PALACE_ELEMENTS2 = {
    1: "\u6C34",
    2: "\u571F",
    3: "\u6728",
    4: "\u6728",
    5: "\u571F",
    6: "\u91D1",
    7: "\u91D1",
    8: "\u571F",
    9: "\u706B"
  };
  var STAR_ELEMENT2 = {
    "\u5929\u84EC": "\u6C34",
    "\u5929\u82AE": "\u571F",
    "\u5929\u51B2": "\u6728",
    "\u5929\u8F85": "\u6728",
    "\u5929\u79BD": "\u571F",
    "\u5929\u5FC3": "\u91D1",
    "\u5929\u67F1": "\u91D1",
    "\u5929\u4EFB": "\u571F",
    "\u5929\u82F1": "\u706B"
  };
  var DOOR_ELEMENT2 = {
    "\u4F11\u95E8": "\u6C34",
    "\u6B7B\u95E8": "\u571F",
    "\u4F24\u95E8": "\u6728",
    "\u675C\u95E8": "\u6728",
    "\u5F00\u95E8": "\u91D1",
    "\u60CA\u95E8": "\u91D1",
    "\u751F\u95E8": "\u571F",
    "\u666F\u95E8": "\u706B"
  };
  var GOD_SHORT_NAME2 = {
    "\u503C\u7B26": "\u7B26",
    "\u817E\u86C7": "\u86C7",
    "\u592A\u9634": "\u9634",
    "\u516D\u5408": "\u5408",
    "\u767D\u864E": "\u864E",
    "\u7384\u6B66": "\u7384",
    "\u4E5D\u5730": "\u5730",
    "\u4E5D\u5929": "\u5929",
    "\u87A3\u86C7": "\u86C7"
  };
  var STEM_WX = {
    "\u7532": "\u6728",
    "\u4E59": "\u6728",
    "\u4E19": "\u706B",
    "\u4E01": "\u706B",
    "\u620A": "\u571F",
    "\u5DF1": "\u571F",
    "\u5E9A": "\u91D1",
    "\u8F9B": "\u91D1",
    "\u58EC": "\u6C34",
    "\u7678": "\u6C34"
  };
  var GRAVE_MAP = {
    "\u706B": [6],
    "\u6C34": [4],
    "\u91D1": [8],
    "\u6728": [2],
    "\u571F": [4]
  };
  function wxRestricts3(a, b) {
    const r = { "\u91D1": "\u6728", "\u6728": "\u571F", "\u571F": "\u6C34", "\u6C34": "\u706B", "\u706B": "\u91D1" };
    return r[a] === b;
  }
  function arrangeDiPan(juShu, isYangdun) {
    const result = /* @__PURE__ */ new Map();
    if (isYangdun) {
      SANQI_LIUYI.forEach((stem, i) => {
        const pos = (juShu - 1 + i) % 9 + 1;
        result.set(pos, stem);
      });
    } else {
      SANQI_LIUYI.forEach((stem, i) => {
        let pos = juShu - i;
        while (pos < 1) pos += 9;
        result.set(pos, stem);
      });
    }
    return result;
  }
  var JIAZI = [];
  for (let i = 0; i < 60; i++) {
    JIAZI.push(STEMS[i % 10] + BRANCHES[i % 12]);
  }
  function getXunShou3m(ganzhi) {
    const idx = JIAZI.indexOf(ganzhi);
    if (idx < 0) return "\u7532\u5B50";
    const xunIdx = Math.floor(idx / 10) * 10;
    return JIAZI[xunIdx];
  }
  function getBranchIndex(branch) {
    return BRANCHES.indexOf(branch);
  }
  function getZhiFuInfo(xunShou, diPan) {
    const zhiFuStem = LIUJIA_XUN[xunShou] || "\u620A";
    let position = 5;
    for (const [pos, stem] of diPan.entries()) {
      if (stem === zhiFuStem) {
        position = pos;
        break;
      }
    }
    const star = Object.keys(STAR_ORIGINAL_POSITIONS).find((s) => STAR_ORIGINAL_POSITIONS[s] === position) || "\u5929\u79BD";
    return { star, position, heavenlyStem: zhiFuStem };
  }
  function getZhiFuLuoGong(shiGanZhi, xunShou, diPan) {
    const timeStemRaw = shiGanZhi[0];
    const actualTimeStem = timeStemRaw === "\u7532" ? LIUJIA_XUN[xunShou] || "\u620A" : timeStemRaw;
    let rawPosition = 5;
    for (const [pos, stem] of diPan.entries()) {
      if (stem === actualTimeStem) {
        rawPosition = pos;
        break;
      }
    }
    const position = rawPosition === 5 ? 2 : rawPosition;
    return { position, rawPosition, timeStem: actualTimeStem };
  }
  function getZhiShiInfo(shiGanZhi, zhiFuGong, isYangdun) {
    const actualZhiFuGong = zhiFuGong === 5 ? 2 : zhiFuGong;
    const zhiShiMen = Object.keys(GATE_ORIGINAL_POSITIONS).find(
      (g) => GATE_ORIGINAL_POSITIONS[g] === actualZhiFuGong
    ) || "\u4F11\u95E8";
    const xunShou = getXunShou3m(shiGanZhi);
    const xunBranch = xunShou[1];
    const shiBranch = shiGanZhi[1];
    const steps = (getBranchIndex(shiBranch) - getBranchIndex(xunBranch) + 12) % 12;
    let position = zhiFuGong;
    for (let i = 0; i < steps; i++) {
      if (isYangdun) {
        position += 1;
        if (position > 9) position = 1;
      } else {
        position -= 1;
        if (position < 1) position = 9;
      }
    }
    if (position === 5) position = 2;
    return { gate: zhiShiMen, position };
  }
  function arrangeTianPan(zhiFuStar, zhiFuLuoGong, diPan) {
    const tianPan = /* @__PURE__ */ new Map();
    const effectiveStar = zhiFuStar === "\u5929\u79BD" ? "\u5929\u82AE" : zhiFuStar;
    const zhiFuIdx = STAR_SEQUENCE.indexOf(effectiveStar);
    const startIdx = PALACE_CLOCKWISE.indexOf(zhiFuLuoGong === 5 ? 2 : zhiFuLuoGong);
    for (let i = 0; i < 8; i++) {
      const palace = PALACE_CLOCKWISE[(startIdx + i) % 8];
      const star = STAR_SEQUENCE[(zhiFuIdx + i) % 8];
      const originPalace = STAR_ORIGINAL_POSITIONS[star];
      const stem = diPan.get(originPalace) || "";
      tianPan.set(palace, { star, heavenlyStem: stem });
    }
    tianPan.set(5, { star: "\u5929\u79BD", heavenlyStem: diPan.get(5) || "" });
    return tianPan;
  }
  function arrangeGates(zhiShiGong, zhiShiGate) {
    const gates = /* @__PURE__ */ new Map();
    const startIdx = PALACE_CLOCKWISE.indexOf(zhiShiGong === 5 ? 2 : zhiShiGong);
    const gateIdx = GATE_SEQUENCE.indexOf(zhiShiGate);
    for (let i = 0; i < 8; i++) {
      gates.set(PALACE_CLOCKWISE[(startIdx + i) % 8], GATE_SEQUENCE[(gateIdx + i) % 8]);
    }
    return gates;
  }
  function arrangeDeities(zhiFuLuoGong, isYangdun) {
    const deities = /* @__PURE__ */ new Map();
    const seq = isYangdun ? PALACE_CLOCKWISE : PALACE_COUNTER_CLOCKWISE;
    const startIdx = seq.indexOf(zhiFuLuoGong === 5 ? 2 : zhiFuLuoGong);
    DEITIES.forEach((shen, i) => {
      deities.set(seq[(startIdx + i) % 8], shen);
    });
    return deities;
  }
  function shiJiaGenerate(hourStem, hourBranch, juNumber, dun, fourPillars, solarTerm) {
    const isYangdun = dun === "yang";
    const shiGanZhi = hourStem + hourBranch;
    const earthPlate = arrangeDiPan(juNumber, isYangdun);
    const xunShou = getXunShou3m(shiGanZhi);
    const zhiFuInfo = getZhiFuInfo(xunShou, earthPlate);
    const zhiFuLuoGong = getZhiFuLuoGong(shiGanZhi, xunShou, earthPlate);
    const zhiShiInfo = getZhiShiInfo(shiGanZhi, zhiFuInfo.position, isYangdun);
    const tianPan = arrangeTianPan(zhiFuInfo.star, zhiFuLuoGong.position, earthPlate);
    const gates = arrangeGates(zhiShiInfo.position, zhiShiInfo.gate);
    const gods = arrangeDeities(zhiFuLuoGong.position, isYangdun);
    const kongWang = getKongWang(hourStem, hourBranch);
    const xunBranchOffset = getBranchIndex(xunShou[1]);
    const TEN_STEMS = ["\u7532", "\u4E59", "\u4E19", "\u4E01", "\u620A", "\u5DF1", "\u5E9A", "\u8F9B", "\u58EC", "\u7678"];
    function getDarkBranch(stem) {
      const idx = TEN_STEMS.indexOf(stem);
      return idx >= 0 ? BRANCHES[(xunBranchOffset + idx) % 12] : "";
    }
    const yiMaBranch = YI_MA_MAP[hourBranch] || "";
    const postHorsePalace = yiMaBranch ? BRANCH_TO_PALACE2[yiMaBranch] || 0 : 0;
    const DI_RING = [6, 1, 8, 3, 4, 9, 2, 7];
    const DI_GOD_YANG = ["\u503C\u7B26", "\u87A3\u86C7", "\u592A\u9634", "\u516D\u5408", "\u767D\u864E", "\u7384\u6B66", "\u4E5D\u5730", "\u4E5D\u5929"];
    const DI_GOD_YIN = ["\u503C\u7B26", "\u4E5D\u5929", "\u4E5D\u5730", "\u7384\u6B66", "\u767D\u864E", "\u516D\u5408", "\u592A\u9634", "\u87A3\u86C7"];
    const diGodOrder = isYangdun ? DI_GOD_YANG : DI_GOD_YIN;
    const timeXunYi = LIUJIA_XUN[xunShou] || "\u620A";
    let diStartPalace = 1;
    for (const [pos, stem] of earthPlate.entries()) {
      if (stem === timeXunYi) {
        diStartPalace = pos === 5 ? 2 : pos;
        break;
      }
    }
    const diStartIdx = DI_RING.indexOf(diStartPalace);
    const diGodMap = {};
    for (let g = 0; g < 8; g++) {
      const palaceIdx = (diStartIdx + g) % 8;
      diGodMap[DI_RING[palaceIdx]] = GOD_SHORT_NAME2[diGodOrder[g]] || "";
    }
    let jiGongTargetPalace = 0;
    const jiGanStemValue = earthPlate.get(5) || "";
    for (const [palace, info] of tianPan.entries()) {
      if (info.star === "\u5929\u82AE" && palace !== 5) {
        jiGongTargetPalace = palace;
        break;
      }
    }
    const PALACE_ORIGINAL_STAR3 = {
      1: "\u5929\u84EC",
      2: "\u5929\u82AE",
      3: "\u5929\u51B2",
      4: "\u5929\u8F85",
      5: "\u5929\u79BD",
      6: "\u5929\u5FC3",
      7: "\u5929\u67F1",
      8: "\u5929\u4EFB",
      9: "\u5929\u82F1"
    };
    const tianYiStar = PALACE_ORIGINAL_STAR3[zhiFuLuoGong.rawPosition] || "";
    const tianYiSearch = tianYiStar === "\u5929\u79BD" ? "\u5929\u82AE" : tianYiStar;
    let tianYiPalace = 0;
    for (const [palace, info] of tianPan.entries()) {
      if (info.star === tianYiSearch && palace !== 5) {
        tianYiPalace = palace;
        break;
      }
    }
    const palaces = [];
    for (let i = 1; i <= 9; i++) {
      const isCenterPalace = i === 5;
      const eStem = earthPlate.get(i) || "";
      const tInfo = tianPan.get(i);
      const hStem = tInfo?.heavenlyStem || "";
      const star = tInfo?.star || (isCenterPalace ? "\u5929\u79BD" : "");
      const door = isCenterPalace ? "" : gates.get(i) || "";
      const god = isCenterPalace ? "" : gods.get(i) || "";
      let hiddenStems = [];
      if (isCenterPalace) {
        const darkStem = eStem;
        if (darkStem) {
          hiddenStems = [darkStem, getDarkBranch(darkStem)];
        }
      } else if (door) {
        const originalPalace = GATE_ORIGINAL_POSITIONS[door];
        const darkStem = originalPalace ? earthPlate.get(originalPalace) || "" : "";
        if (darkStem) {
          hiddenStems = [darkStem, getDarkBranch(darkStem)];
        }
      }
      const marks = [];
      const palaceBranches = PALACE_BRANCHES2[i] || [];
      if (palaceBranches.some((b) => kongWang.includes(b))) {
        marks.push("\u7A7A");
      }
      if (i === postHorsePalace) {
        marks.push("\u9A6C");
      }
      const dElem = DOOR_ELEMENT2[door];
      const pElem = PALACE_ELEMENTS2[i];
      if (dElem && pElem && dElem !== pElem && wxRestricts3(dElem, pElem)) {
        marks.push("\u8FEB");
      }
      if (!isCenterPalace && hStem && (hStem === "\u620A" && i === 3 || hStem === "\u5DF1" && i === 2 || hStem === "\u5E9A" && i === 8 || hStem === "\u8F9B" && i === 9 || hStem === "\u58EC" && i === 4 || hStem === "\u7678" && i === 4)) {
        marks.push("\u5211");
      }
      let hasMu = false;
      if (!isCenterPalace && hStem) {
        const sElem = STEM_WX[hStem];
        if (sElem && GRAVE_MAP[sElem]?.includes(i)) {
          marks.push("\u5893");
          hasMu = true;
        }
      }
      const STEM_GRAVE = {
        "\u7532": 2,
        "\u4E59": 6,
        "\u4E19": 6,
        "\u4E01": 8,
        "\u620A": 6,
        "\u5DF1": 8,
        "\u5E9A": 8,
        "\u8F9B": 4,
        "\u58EC": 4,
        "\u7678": 2
      };
      if (!hasMu && !isCenterPalace && hStem && STEM_GRAVE[hStem] === i) {
        marks.push("\u5893");
      }
      const jiStem = jiGongTargetPalace && i === jiGongTargetPalace && !isCenterPalace ? jiGanStemValue : "";
      const jiMarks = [];
      if (jiStem) {
        if (jiStem === "\u620A" && i === 3 || jiStem === "\u5DF1" && i === 2 || jiStem === "\u5E9A" && i === 8 || jiStem === "\u8F9B" && i === 9 || jiStem === "\u58EC" && i === 4 || jiStem === "\u7678" && i === 4) {
          jiMarks.push("\u5211");
        }
        const jiWx = STEM_WX[jiStem];
        if (jiWx && GRAVE_MAP[jiWx]?.includes(i)) {
          jiMarks.push("\u5893");
        } else if (STEM_GRAVE[jiStem] === i) {
          jiMarks.push("\u5893");
        }
      }
      palaces.push({
        palaceNumber: i,
        palaceName: PALACE_NAMES2[i] || "",
        palaceElement: PALACE_ELEMENTS2[i] || "",
        // 历史遗留: skyStem字段 = 地盘干, earthStem字段 = 天盘干
        skyStem: eStem,
        earthStem: isCenterPalace ? "" : hStem,
        hiddenStems,
        star,
        starElement: STAR_ELEMENT2[star] || "",
        door,
        doorElement: DOOR_ELEMENT2[door] || "",
        god,
        godShort: GOD_SHORT_NAME2[god] || "",
        marks,
        jiMarks: jiMarks.length > 0 ? jiMarks : void 0,
        jiGanStem: jiGongTargetPalace && i === jiGongTargetPalace && !isCenterPalace ? jiGanStemValue : void 0,
        diGod: isCenterPalace ? void 0 : diGodMap[i] || void 0
      });
    }
    return {
      palaces,
      zhiFuStar: zhiFuInfo.star,
      zhiShiDoor: zhiShiInfo.gate,
      zhiFuPalace: zhiFuLuoGong.position,
      zhiShiPalace: zhiShiInfo.position,
      dun,
      juNumber,
      yuan: "",
      type: "shijia",
      kongWang,
      solarTerm,
      tianYiStar,
      tianYiPalace,
      jiGongArrow: jiGongTargetPalace ? {
        palace: jiGongTargetPalace,
        color: STEM_COLORS[jiGanStemValue] || "#DAA520"
      } : void 0,
      fourPillars
    };
  }
  return __toCommonJS(entry_exports);
})();
/**
 * @license MIT
 * @package bigfishmarquis-qimen
 * @name 鲲侯 · 星河易道 奇门排盘引擎
 * @see https://github.com/perfhelf/bigfishmarquis-qimen
 *
 * ⚠️ OPEN-SOURCE COPY — 此文件为开源副本，请勿在此修改。
 * 原始代码位于 metaphysics-app/src/qimen/
 */

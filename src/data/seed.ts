import type { Course, ExamPack, LessonRecord, ScheduleSlot } from "../types";

export const INITIAL_COURSES: Course[] = [
  {
    id: "fin-301",
    code: "FIN301",
    name: "Quản trị tài chính",
    credits: 3,
    lecturer: "TS. Nguyễn Minh Khôi",
    room: "B2-405",
    color: "#C2412D",
    grade10: 8.2,
    examDate: "2026-12-30",
    completed: false,
  },
  {
    id: "eco-204",
    code: "ECO204",
    name: "Kinh tế lượng",
    credits: 3,
    lecturer: "PGS. Trần Thu Hà",
    room: "A1-208",
    color: "#1F6E5C",
    grade10: 7.4,
    examDate: "2027-01-04",
    completed: false,
  },
  {
    id: "mis-210",
    code: "MIS210",
    name: "Cơ sở dữ liệu",
    credits: 3,
    lecturer: "ThS. Lê Quốc Bảo",
    room: "C3-301",
    color: "#364B63",
    grade10: 8.8,
    examDate: "2027-01-09",
    completed: false,
  },
  {
    id: "ux-115",
    code: "DES115",
    name: "Tư duy thiết kế UI/UX",
    credits: 3,
    lecturer: "ThS. Phạm Ngọc Anh",
    room: "Studio D2",
    color: "#8B5E34",
    grade10: 9.0,
    examDate: null,
    completed: true,
  },
  {
    id: "eng-102",
    code: "ENG102",
    name: "Tiếng Anh học thuật",
    credits: 3,
    lecturer: "Cô Lan Phương",
    room: "B1-102",
    color: "#6B5B73",
    grade10: 6.8,
    examDate: null,
    completed: true,
  },
];

export const INITIAL_SLOTS: ScheduleSlot[] = [
  {
    id: "slot-1",
    courseId: "fin-301",
    courseName: "Quản trị tài chính",
    dayOfWeek: 2,
    startTime: "07:30",
    endTime: "09:50",
    room: "B2-405",
    lecturer: "TS. Nguyễn Minh Khôi",
  },
  {
    id: "slot-2",
    courseId: "eco-204",
    courseName: "Kinh tế lượng",
    dayOfWeek: 3,
    startTime: "09:55",
    endTime: "12:15",
    room: "A1-208",
    lecturer: "PGS. Trần Thu Hà",
  },
  {
    id: "slot-3",
    courseId: "mis-210",
    courseName: "Cơ sở dữ liệu",
    dayOfWeek: 4,
    startTime: "13:00",
    endTime: "15:20",
    room: "C3-301",
    lecturer: "ThS. Lê Quốc Bảo",
  },
  {
    id: "slot-4",
    courseId: "fin-301",
    courseName: "Quản trị tài chính (BT)",
    dayOfWeek: 5,
    startTime: "09:55",
    endTime: "11:30",
    room: "B2-405",
    lecturer: "TS. Nguyễn Minh Khôi",
  },
  {
    id: "slot-5",
    courseId: "mis-210",
    courseName: "Thực hành SQL",
    dayOfWeek: 6,
    startTime: "07:30",
    endTime: "09:50",
    room: "Lab C1-04",
    lecturer: "ThS. Lê Quốc Bảo",
  },
];

export const INITIAL_LESSONS: LessonRecord[] = [
  {
    id: "lesson-seed-1",
    courseId: "fin-301",
    title: "Buổi 7 — Chi phí vốn WACC & Tiêu chuẩn NPV/IRR",
    recordedAt: "2026-12-24T08:45:00",
    durationSec: 2860,
    modeUsed: "speakers",
    examFocusMarkers: ["08:14", "21:40", "39:05"],
    transcript:
      "[spk:0 08:14] Phần này chắc chắn có câu bài tập trong đề thi cuối kỳ. Khi tính WACC, các em phải dùng tỷ trọng theo giá trị thị trường, không dùng giá trị sổ sách nếu đề cho cả hai.\n[spk:0 21:40] Lưu ý lá chắn thuế của nợ vay là (1 - T). Với dự án có dòng tiền không đều dấu, IRR có thể cho nhiều nghiệm nên ưu tiên NPV.\n[spk:0 39:05] Tuần sau nộp bài tập nhóm chương 6 trước 23h59 thứ Sáu.",
    structuredNote: {
      title: "Chi phí vốn WACC & Tiêu chuẩn NPV/IRR",
      key_points: [
        "Luôn ưu tiên tỷ trọng nguồn vốn theo giá trị thị trường khi tính WACC.",
        "NPV là tiêu chuẩn tin cậy nhất khi các dự án loại trừ lẫn nhau hoặc dòng tiền đổi dấu nhiều lần.",
        "Chi phí nợ vay sau thuế đã phản ánh lợi ích lá chắn thuế (1 − T).",
      ],
      formulas_and_examples: [
        "WACC = (E / V) · Re + (D / V) · Rd · (1 − T)",
        "NPV = Σ [CFt / (1 + r)^t] − CF0",
      ],
      lecturer_reminders: [
        "Đề thi cuối kỳ chắc chắn có 1 bài tập tính WACC kèm lá chắn thuế.",
        "Không nhầm giữa tỷ trọng giá trị sổ sách và giá trị thị trường.",
      ],
      assignments: ["Nộp bài tập nhóm chương 6 trước 23:59 thứ Sáu tuần sau."],
      exam_focus_clips: [
        {
          timestamp: "08:14",
          summary: "Bắt buộc dùng tỷ trọng theo giá trị thị trường trong WACC.",
          citation: "[Buổi 7, 08:14]",
        },
        {
          timestamp: "21:40",
          summary: "Lá chắn thuế (1 − T) và lý do ưu tiên NPV thay vì IRR.",
          citation: "[Buổi 7, 21:40]",
        },
      ],
    },
  },
];

export const INITIAL_EXAM_PACK: ExamPack = {
  courseId: "fin-301",
  title: "Đề cương nhanh — Quản trị tài chính (Giữa kỳ & Cuối kỳ)",
  overview:
    "Tổng hợp từ ghi chú buổi học có gắn trích dẫn thời gian, tập trung vào định giá dự án và chi phí sử dụng vốn.",
  must_know_concepts: [
    {
      topic: "Tỷ trọng tính WACC",
      explanation: "Ưu tiên giá trị thị trường (Market Value) của vốn chủ và nợ vay thay vì giá trị sổ sách.",
      citation: "[Buổi 7, 08:14]",
    },
    {
      topic: "Lá chắn thuế nợ vay",
      explanation: "Lãi vay được khấu trừ thuế TNDN nên chi phí nợ thực tế bằng Rd × (1 − T).",
      citation: "[Buổi 7, 21:40]",
    },
  ],
  practice_questions: [
    {
      question: "Vì sao NPV thường được ưu tiên hơn IRR khi dòng tiền dự án đổi dấu nhiều lần?",
      hint: "Xem xét số nghiệm của phương trình IRR.",
      answer: "Phương trình IRR có thể xuất hiện nhiều nghiệm hoặc không có nghiệm thực, trong khi NPV luôn cho một giá trị duy nhất phản ánh trực tiếp giá trị gia tăng cho cổ đông.",
      difficulty: "Trung bình",
    },
    {
      question: "Công ty có Rd = 10%, thuế suất T = 20%. Chi phí nợ vay sau thuế là bao nhiêu?",
      hint: "Áp dụng công thức Rd × (1 − T).",
      answer: "10% × (1 − 0.20) = 8%.",
      difficulty: "Dễ",
    },
  ],
  flashcards: [
    {
      front: "Công thức WACC có thuế?",
      back: "WACC = (E/V)·Re + (D/V)·Rd·(1 − T)",
      citation: "[Buổi 7, 21:40]",
    },
    {
      front: "Dùng tỷ trọng sổ sách hay thị trường khi tính WACC?",
      back: "Luôn ưu tiên tỷ trọng theo giá trị thị trường nếu đề bài cung cấp đủ dữ liệu.",
      citation: "[Buổi 7, 08:14]",
    },
  ],
};

export function grade10To4(grade10: number): number {
  if (grade10 >= 8.5) return 4.0;
  if (grade10 >= 8.0) return 3.5;
  if (grade10 >= 7.0) return 3.0;
  if (grade10 >= 6.5) return 2.5;
  if (grade10 >= 5.5) return 2.0;
  if (grade10 >= 5.0) return 1.5;
  if (grade10 >= 4.0) return 1.0;
  return 0.0;
}

export function grade10ToLetter(grade10: number): string {
  if (grade10 >= 8.5) return "A";
  if (grade10 >= 8.0) return "B+";
  if (grade10 >= 7.0) return "B";
  if (grade10 >= 6.5) return "C+";
  if (grade10 >= 5.5) return "C";
  if (grade10 >= 5.0) return "D+";
  if (grade10 >= 4.0) return "D";
  return "F";
}

export const COURSE_COLOR_PALETTE = [
  "#C2412D", // Cinnabar
  "#1F6E5C", // Imperial Jade
  "#364B63", // Slate Ink
  "#8B5E34", // Warm Ochre
  "#6B5B73", // Plum Wash
  "#2F5D8A", // Indigo Porcelain
];

export function daysUntil(dateStr: string | null): number | null {
  if (!dateStr) return null;
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr.trim());
  if (!match) return null;
  const [, y, m, d] = match;
  const targetUtc = Date.UTC(Number(y), Number(m) - 1, Number(d));
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((targetUtc - todayUtc) / 86_400_000);
}

export function getTodayDayOfWeek(): number {
  const jsDay = new Date().getDay(); // 0=Sun, 1=Mon, ..., 6=Sat
  return jsDay === 0 ? 8 : jsDay + 1; // 2=Thứ 2, ..., 7=Thứ 7, 8=Chủ nhật
}

export function isFlashcardDue(nextReviewAt?: number | null, now = Date.now()): boolean {
  if (!nextReviewAt) return true;
  return nextReviewAt <= now;
}

export function formatNextReviewLabel(nextReviewAt?: number | null, now = Date.now()): string {
  if (!nextReviewAt || nextReviewAt <= now) return "Đến hạn ôn hôm nay";
  const diffHours = Math.ceil((nextReviewAt - now) / (1000 * 60 * 60));
  if (diffHours < 24) return `Ôn lại sau ${diffHours} giờ`;
  const diffDays = Math.ceil(diffHours / 24);
  return `Ôn lại sau ${diffDays} ngày`;
}

export function formatDuration(seconds: number): string {
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

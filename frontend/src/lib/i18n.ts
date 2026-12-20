import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';

const resources = {
  en: {
    translation: {
      app: {
        name: 'NEXORA HR',
        tagline: 'Your People. Your Intelligence. Your Growth.',
        searchPlaceholder: 'Search employees, commands, or jump to...',
      },
      nav: {
        overview: 'Executive Overview',
        employees: 'People Directory',
        organization: 'Organization & Chart',
        rbac: 'Roles & Permissions',
        audit: 'Immutable Audit Log',
        settings: 'Settings & Security',
        signOut: 'Sign out',
      },
      dashboard: {
        title: 'Workforce Operating System',
        subtitle: 'Multi-country organizational foundation, security posture, and people insights.',
        totalHeadcount: 'Total Headcount',
        activeStaff: 'Active Workforce',
        probation: 'In Probation',
        pendingOnboarding: 'Pending Onboarding',
        countriesAndBranches: 'Entities & Branches',
      },
      employees: {
        title: 'People Directory',
        addEmployee: 'Add Employee',
        bulkImport: 'Bulk CSV Import',
        exportCsv: 'Export CSV',
        search: 'Search by name, code, email, or designation...',
      },
    },
  },
  si: {
    translation: {
      app: {
        name: 'NEXORA HR',
        tagline: 'ඔබේ පිරිස. ඔබේ බුද්ධිය. ඔබේ වර්ධනය.',
        searchPlaceholder: 'සේවකයින් හෝ විධාන සොයන්න...',
      },
      nav: {
        overview: 'විධායක දළ විශ්ලේෂණය',
        employees: 'සේවක නාමාවලිය',
        organization: 'ආයතනික ව්‍යුහය',
        rbac: 'භූමිකා සහ අවසර',
        audit: 'වෙනස් කළ නොහැකි විගණන ලොගය',
        settings: 'සැකසුම් සහ ආරක්ෂාව',
        signOut: 'ඉවත් වන්න',
      },
      dashboard: {
        title: 'ශ්‍රම බලකා මෙහෙයුම් පද්ධතිය',
        subtitle: 'බහු-රට ආයතනික පදනම සහ සේවක තොරතුරු.',
        totalHeadcount: 'මුළු සේවක සංඛ්‍යාව',
        activeStaff: 'සක්‍රීය සේවකයින්',
        probation: 'පරිවාස කාලය',
        pendingOnboarding: 'බඳවාගැනීමේ කාර්යයන්',
        countriesAndBranches: 'රටවල් සහ ශාඛා',
      },
      employees: {
        title: 'සේවක නාමාවලිය',
        addEmployee: 'සේවකයෙකු එක් කරන්න',
        bulkImport: 'CSV ආනයනය',
        exportCsv: 'CSV නිර්යාතය',
        search: 'නම, කේතය හෝ තනතුර අනුව සොයන්න...',
      },
    },
  },
  ta: {
    translation: {
      app: {
        name: 'NEXORA HR',
        tagline: 'உங்கள் மக்கள். உங்கள் நுண்ணறிவு. உங்கள் வளர்ச்சி.',
        searchPlaceholder: 'ஊழியர்கள் அல்லது கட்டளைகளைத் தேடுங்கள்...',
      },
      nav: {
        overview: 'நிர்வாக கண்ணோட்டம்',
        employees: 'ஊழியர் அடைவு',
        organization: 'நிறுவன அமைப்பு',
        rbac: 'பங்குகள் & அனுமதிகள்',
        audit: 'மாற்ற முடியாத தணிக்கை பதிவு',
        settings: 'அமைப்புகள் & பாதுகாப்பு',
        signOut: 'வெளியேறு',
      },
      dashboard: {
        title: 'பணியாளர் இயக்க முறைமை',
        subtitle: 'பல நாடு நிறுவன அடித்தளம் மற்றும் பணியாளர் விவரங்கள்.',
        totalHeadcount: 'மொத்த ஊழியர்கள்',
        activeStaff: 'செயலில் உள்ள பணியாளர்கள்',
        probation: 'தகுதிகாண் காலம்',
        pendingOnboarding: 'நிலுவையில் உள்ள பணிகள்',
        countriesAndBranches: 'நாடுகள் & கிளைகள்',
      },
      employees: {
        title: 'ஊழியர் அடைவு',
        addEmployee: 'ஊழியரைச் சேர்',
        bulkImport: 'CSV இறக்குமதி',
        exportCsv: 'CSV ஏற்றுமதி',
        search: 'பெயர், குறியீடு அல்லது பதவி மூலம் தேடுங்கள்...',
      },
    },
  },
};

i18n.use(initReactI18next).init({
  resources,
  lng: localStorage.getItem('nexora_locale') || 'en',
  fallbackLng: 'en',
  interpolation: { escapeValue: false },
});

export default i18n;

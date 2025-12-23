package org.example;

import org.apache.commons.cli.*;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class Main {

    // Список для имен входящих файлов
    private static List<String> fileNamesIn;
    // Массив имен для результирующих файлов
    private static List<String> fileNamesOut;

    // Списки для целых чисел, вещественных чисел и строк, куда считываются данные из входящих файлов
    private static List<String> arrayListLongs;
    private static List<String> arrayListDoubles;
    private static List<String> arrayListStrings;

    // Спсисок, содержащий 3 вышестоящие коллекции
    private static List<List<String>> results;


    public static void main(String[] args) {

        // Инициализация списков
        fileNamesIn = new ArrayList<>();
        fileNamesOut = new ArrayList<>();
        // Добавляем имена результирующих файлов массив
        fileNamesOut.add("integers.txt");
        fileNamesOut.add("floats.txt");
        fileNamesOut.add("strings.txt");

        arrayListLongs = new ArrayList<>();
        arrayListDoubles = new ArrayList<>();
        arrayListStrings = new ArrayList<>();
        results = new ArrayList<>();
        results.add(arrayListLongs);
        results.add(arrayListDoubles);
        results.add(arrayListStrings);

        // Определение опций
        Options options = new Options();
        // Создаем опцию -o для задания пути для выходных файлов
        Option pathOption = new Option("o", "files", true, "Задать путь для выходных файлов");
        pathOption.setRequired(false);
        options.addOption(pathOption);

        // Создаем опцию -s для задания пути для выходных файлов
        Option shortInfoOption = new Option("s", "shortInfo", false, "Вывести краткую статистику по файлам в консоль");
        shortInfoOption.setRequired(false);
        options.addOption(shortInfoOption);

        // Создаем опцию -s для задания пути для выходных файлов
        Option fullInfoOption = new Option("f", "fullInfo", false, "Вывести полную статистику по файлам в консоль");
        fullInfoOption.setRequired(false);
        options.addOption(fullInfoOption);

        // Создаем опцию -p для задания префикса имен для выходных файлов
        Option prefixOption = new Option("p", "prefix", true, "Добавить префикс перед именами выходных файлов");
        prefixOption.setRequired(false);
        options.addOption(prefixOption);

        // Создаем опцию -a для режима добавления в существующие файлы
        Option addDataOption = new Option("a", "writeAdd", false, "Добавить информацию в существующие файлы");
        addDataOption.setRequired(false);
        options.addOption(addDataOption);

        CommandLineParser parser = new DefaultParser();
        HelpFormatter formatter = new HelpFormatter();
        CommandLine cmd;

        // Считываем в виде параметров из командной строки имена файлов
        try {
            cmd = parser.parse(options, args);
            String[] positionalArgs = cmd.getArgs();
            for (String argument : positionalArgs) {
                if (argument.matches(".*\\.txt$")) {
                    fileNamesIn.add(argument);
                } else
                    System.out.println("- " + argument + " - не файл txt");
            }
        } catch (ParseException e) {
            System.err.println("Ошибка при вводе ключа: " + e.getMessage());
            formatter.printHelp("Опции: ", options); // Показать справку
            System.exit(0);
        }

        // Обработка ключей -p и -o
        try {
            cmd = parser.parse(options, args);
            // если в командную строку передан ключ -p
            if (cmd.hasOption("p")) {
                String prefix = cmd.getOptionValue("p");
                String names = "";
                for (int i = 0; i < fileNamesOut.size(); i++) {
                    names = fileNamesOut.get(i);
                    fileNamesOut.set(i, (prefix + names));
                }
            }

            // если в командную строку передан ключ -o
            if (cmd.hasOption("o")) {
                String filePath = cmd.getOptionValue("o");
                try {
                    Path dirPath = Paths.get(filePath.substring(1));
                    Files.createDirectories(dirPath);
                } catch (InvalidPathException e) {
                    System.err.println("Некорректный путь к выходным файлам! - " + e);
                    System.exit(0);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                String names = "";
                for (int i = 0; i < fileNamesOut.size(); i++) {
                    names = fileNamesOut.get(i);
                    fileNamesOut.set(i, (filePath + "/" + names).substring(1));
                }
            }
        } catch (ParseException e) {
            System.err.println("Ошибка при вводе ключа: " + e.getMessage());
            formatter.printHelp("Опции: ", options); // Показать справку
            System.exit(0);
        }

        //Чтение переданных файлов
        readInputFiles();

        // если в командную строку передан ключ -a
        try {
            cmd = parser.parse(options, args);
            if (cmd.hasOption("a")) {
                String fileWrite = cmd.getOptionValue("a");
                writeToFilesAdd();
            } else {
                writeToFiles();
            }
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }

        // Чтение из итоговых файлов и обновление данных по содержанию на случай добавления информации - ключ -a
        readExistFiles();

        // Если в командную строку передан ключ -s
        try {
            cmd = parser.parse(options, args);
            // если в командную строку передан ключ -s
            if (cmd.hasOption("s")) {
                String shortInfo = cmd.getOptionValue("s");
                printInfoShort();
            }

            // если в командную строку передан ключ -f
            if (cmd.hasOption("f")) {
                String fullInfo = cmd.getOptionValue("f");
                printInfoFull();
            }
        } catch (ParseException e) {
            System.err.println("Ошибка при вводе ключа: " + e.getMessage());
            formatter.printHelp("Опции: ", options); // Показать справку
            System.exit(0);
        }
    }

// / //////////////////////////////////////////////////
    // ОСНОВНЫЕ МЕТОДЫ ВЫЧИСЛЕНИЙ

    // Чтение из итоговых файлов и обновление данных по содержанию на случай добавления информации - ключ -a
    public static void readExistFiles() {
        for (int i = 0; i < fileNamesOut.size(); i++) {
            FileReader fileReader = null;
            try {
                fileReader = new FileReader(fileNamesOut.get(i));
            } catch (FileNotFoundException e) {
                continue;
            }
            BufferedReader reader = new BufferedReader(fileReader);
            String line = null;
            results.get(i).clear();
            while (true) {
                try {
                    if (!((line = reader.readLine()) != null)) break;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                results.get(i).add(line);
            }
            try {
                reader.close();
                fileReader.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    // Запись в файл с перезаписыванием
    public static void writeToFiles() {
        if (arrayListLongs.size() > 0) {

            FileWriter fileWriterLong = null;
            try {
                fileWriterLong = new FileWriter(fileNamesOut.get(0));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            for (String longs : arrayListLongs) {
                try {
                    fileWriterLong.write(longs + '\n');
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
            try {
                fileWriterLong.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        if (arrayListDoubles.size() > 0) {
            FileWriter fileWriterDouble = null;
            try {
                fileWriterDouble = new FileWriter(fileNamesOut.get(1));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            for (String doubles : arrayListDoubles) {
                try {
                    fileWriterDouble.write(doubles + '\n');
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            try {
                fileWriterDouble.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (arrayListStrings.size() > 0) {
            FileWriter fileWriterString = null;
            try {

                fileWriterString = new FileWriter(fileNamesOut.get(2));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            for (String strings : arrayListStrings) {
                try {
                    fileWriterString.write(strings + '\n');
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
            try {
                fileWriterString.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }


    //Чтение переданных файлов
    public static void readInputFiles() {
        for (String file : fileNamesIn) {
            FileReader fileReader = null;
            try {
                fileReader = new FileReader(file);
            } catch (FileNotFoundException e) {
                file = null;
                continue;
            }
            BufferedReader reader = new BufferedReader(fileReader);
            String line = null;
            while (true) {
                try {
                    if (!((line = reader.readLine()) != null)) break;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                if (isLong(line)) {
                    arrayListLongs.add(line);
                } else if (isDouble(line)) {
                    arrayListDoubles.add(line);
                } else {
                    arrayListStrings.add(line);
                }
            }
            try {
                reader.close();
                fileReader.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }


    // Запись в файл с добавлением
    public static void writeToFilesAdd() {
        FileWriter fileWriterLong = null;
        try {
            fileWriterLong = new FileWriter(fileNamesOut.get(0), true);
        } catch (FileNotFoundException e) {
            System.err.println("Некорректное имя файла! - " + e);
            System.exit(0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        for (String longs : arrayListLongs) {
            try {
                fileWriterLong.write(longs + '\n');
            } catch (FileNotFoundException e) {
                System.err.println("Некорректное имя файла! - " + e);
                System.exit(0);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        try {
            fileWriterLong.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        FileWriter fileWriterDouble = null;
        try {
            fileWriterDouble = new FileWriter(fileNamesOut.get(1), true);
        } catch (FileNotFoundException e) {
            System.err.println("Некорректное имя файла! - " + e);
            System.exit(0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        for (String doubles : arrayListDoubles) {
            try {
                fileWriterDouble.write(doubles + '\n');
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        try {
            fileWriterDouble.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        FileWriter fileWriterString = null;
        try {
            fileWriterString = new FileWriter(fileNamesOut.get(2), true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        for (String strings : arrayListStrings) {
            try {
                fileWriterString.write(strings + '\n');
            } catch (FileNotFoundException e) {
                System.err.println("Некорректное имя файла! - " + e);
                System.exit(0);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        try {
            fileWriterString.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    // Вывод краткой статистки: опция -s
    public static void printInfoShort() {

        System.out.println("КРАТКАЯ СТАТИТСТИКА:");
        System.out.println("Количество элементов:");
        for (int i = 0; i < results.size(); i++) {
            System.out.println("файл " + fileNamesOut.get(i) + ": " + results.get(i).size() + " элементов");
        }
        System.out.println("");
    }

    // Вывод полной статистики: опция-f
    public static void printInfoFull() {

        System.out.println("ПОЛНАЯ СТАТИТСТИКА:");
        // Для целых чисел
        if (arrayListLongs.size() > 0) {
            System.out.println("Файл : " + fileNamesOut.get(0));
            System.out.println("Количество элементов: " + arrayListLongs.size());
            List<Long> listLong = new ArrayList<>();
            for (String s : arrayListLongs) {
                listLong.add(Long.parseLong(s));
            }
            Collections.sort(listLong);
            System.out.println("Максимальное значение: " + listLong.get(listLong.size() - 1));
            System.out.println("Минимальное значение: " + listLong.get(0));
            // Сумма всех элементов
            long sumLong = 0;
            for (long number : listLong) { // Iterate through each element in the list
                sumLong += number;           // Add the element to the sum
            }
            System.out.println("Сумма элементов: " + sumLong);
            // Среднее
            double avgLong = sumLong / listLong.size();
            System.out.println("Среднее: " + avgLong);
            System.out.println("");
        }

        // Для вещественных чисел
        if (arrayListDoubles.size() > 0) {
            System.out.println("Файл : " + fileNamesOut.get(1));
            System.out.println("Количество элементов: " + arrayListDoubles.size());
            List<Double> listDouble = new ArrayList<>();
            for (String s : arrayListDoubles) {
                listDouble.add(Double.parseDouble(s));
            }
            Collections.sort(listDouble);
            System.out.println("Максимальное значение: " + listDouble.get(listDouble.size() - 1));
            System.out.println("Минимальное значение: " + listDouble.get(0));
            // Сумма всех элементов
            double sumDouble = 0;
            for (double number : listDouble) { // Iterate through each element in the list
                sumDouble += number;           // Add the element to the sum
            }
            System.out.println("Сумма элементов: " + sumDouble);
            // Среднее
            double avgDouble = sumDouble / listDouble.size();
            System.out.println("Среднее: " + avgDouble);
            System.out.println();
        }

        // Для строк
        if (arrayListStrings.size() > 0) {
            System.out.println("Файл : " + fileNamesOut.get(2));
            System.out.println("Количество элементов: " + arrayListStrings.size());
            Collections.sort(arrayListStrings, new Comparator<String>() {
                @Override
                public int compare(String s1, String s2) {
                    return Integer.compare(s1.length(), s2.length());
                }
            });
            System.out.println("Самая длинная строка (символов): " + arrayListStrings.get(arrayListStrings.size() - 1) + '\n'
                    + " - " + arrayListStrings.get(arrayListStrings.size() - 1).toCharArray().length);
            System.out.println("Самая короткая строка (символов): " + arrayListStrings.get(0) + '\n'
                    + " - " + arrayListStrings.get(0).toCharArray().length);
        }
    }

    // метод валидации для целых чисел
    public static boolean isLong(String line) {
        if (line.matches("^[+-]?\\d{1,19}$"))
            return true;
        else
            return false;
    }

    // метод валидации для вещественных чисел
    public static boolean isDouble(String line) {
        if (line.matches("^[-+]?\\d*\\.?\\d+(?:[eE][-+]?\\d+)?$|^[-+]?\\d+/\\d+$"))
            return true;
        else
            return false;
    }
}
package com.example.notificationservice.config;

import java.util.*;
import java.util.stream.*;



public class MainClass {

    public static void main(String[] args) {

        int[] arr = {4, 5, 4, 5, 4, 6};

        Map<Integer, Long> freq = Arrays.stream(arr).boxed()
                .collect(Collectors.groupingBy(
                        x -> x,                   // key = element
                        Collectors.counting()     // value = frequency
                ));

       // System.out.println(freq);


        //
        Map<Integer,Long> frequencyMap = new HashMap<>();

        for(int i : arr) {
            frequencyMap.put(i, frequencyMap.getOrDefault(i, 0L) + 1);
        }

//        frequencyMap.forEach((k,v)->{
//            System.out.println(k +" is repeated "+v +" times");
//        });

        Arrays.sort(arr);

        int i =0;

        while(i < arr.length){

            int frequencyCounter = 1;
            while(i + frequencyCounter < arr.length && arr[i+frequencyCounter] == arr[i]){
                frequencyCounter++;
            }
            System.out.println(arr[i] +" is repeated "+frequencyCounter+" times");
            i = i+frequencyCounter;
        }

    }



    }

